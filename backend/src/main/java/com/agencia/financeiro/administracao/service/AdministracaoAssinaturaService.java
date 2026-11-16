package com.agencia.financeiro.administracao.service;

import com.agencia.financeiro.administracao.dao.AuditoriaPlataformaRepository;
import com.agencia.financeiro.administracao.dao.ConcessaoPlataformaRepository;
import com.agencia.financeiro.administracao.dto.AcaoAssinaturaRequest;
import com.agencia.financeiro.administracao.dto.AssinaturaAdministrativaResponse;
import com.agencia.financeiro.administracao.dto.ValidadeAssinaturaRequest;
import com.agencia.financeiro.administracao.model.AuditoriaPlataforma;
import com.agencia.financeiro.administracao.model.ConcessaoPlataforma;
import com.agencia.financeiro.assinatura.dao.AssinaturaRepository;
import com.agencia.financeiro.assinatura.enums.StatusAssinatura;
import com.agencia.financeiro.assinatura.model.Assinatura;
import com.agencia.financeiro.assinatura.service.AssinaturaService;
import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import com.agencia.financeiro.empresa.enums.StatusEmpresa;
import com.agencia.financeiro.usuario.model.Usuario;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Comandos administrativos de assinatura. Autorizacao viva antes do alvo, locks na ordem de T2,
 * versao conferida, auditoria allowlist na mesma transacao e sem efeito em plano, empresa ou usuarios.
 */
@Service
@Transactional
public class AdministracaoAssinaturaService {
    private static final int MOTIVO_MAXIMO = 500;

    private final AutorizacaoPlataformaService autorizacao;
    private final ConcessaoPlataformaRepository concessoes;
    private final AssinaturaRepository assinaturas;
    private final AuditoriaPlataformaRepository auditoria;
    private final EntityManager em;
    private final AssinaturaService regra;

    public AdministracaoAssinaturaService(AutorizacaoPlataformaService autorizacao,
            ConcessaoPlataformaRepository concessoes, AssinaturaRepository assinaturas,
            AuditoriaPlataformaRepository auditoria, EntityManager em, AssinaturaService regra) {
        this.autorizacao = autorizacao;
        this.concessoes = concessoes;
        this.assinaturas = assinaturas;
        this.auditoria = auditoria;
        this.em = em;
        this.regra = regra;
    }

    public AssinaturaAdministrativaResponse ativar(Long id, ValidadeAssinaturaRequest requisicao) {
        return executar(id, requisicao, "ativar", (assinatura, agora, expiracao) -> {
            exigirStatus(assinatura, StatusAssinatura.PENDENTE, "ativar");
            OffsetDateTime inicio = iniciarEm(assinatura, agora);
            assinatura.setStatus(StatusAssinatura.ATIVA);
            assinatura.setIniciaEm(inicio);
            assinatura.setExpiraEm(expiracao);
        });
    }

    public AssinaturaAdministrativaResponse suspender(Long id, AcaoAssinaturaRequest requisicao) {
        return executar(id, requisicao, "suspender", (assinatura, agora, expiracao) -> {
            exigirStatus(assinatura, StatusAssinatura.ATIVA, "suspender");
            assinatura.setStatus(StatusAssinatura.SUSPENSA);
        });
    }

    public AssinaturaAdministrativaResponse reativar(Long id, ValidadeAssinaturaRequest requisicao) {
        return executar(id, requisicao, "reativar", (assinatura, agora, expiracao) -> {
            if (assinatura.getStatus() != StatusAssinatura.SUSPENSA && assinatura.getStatus() != StatusAssinatura.EXPIRADA) {
                throw new ExcecaoApi(HttpStatus.CONFLICT, "Transicao incompativel para reativar.");
            }
            OffsetDateTime inicio = iniciarEm(assinatura, agora);
            assinatura.setStatus(StatusAssinatura.ATIVA);
            assinatura.setIniciaEm(inicio);
            assinatura.setExpiraEm(expiracao);
        });
    }

    public AssinaturaAdministrativaResponse alterarValidade(Long id, ValidadeAssinaturaRequest requisicao) {
        return executar(id, requisicao, "alterar_validade", (assinatura, agora, expiracao) -> {
            StatusAssinatura status = assinatura.getStatus();
            if (status == StatusAssinatura.CANCELADA || status == StatusAssinatura.AVALIACAO) {
                throw new ExcecaoApi(HttpStatus.CONFLICT, "Assinatura cancelada ou em avaliacao nao admite validade.");
            }
            if (assinatura.getExpiraEm() != null && assinatura.getExpiraEm().isEqual(expiracao)) {
                throw new ExcecaoApi(HttpStatus.CONFLICT, "Validade inalterada.");
            }
            assinatura.setExpiraEm(expiracao);
        });
    }

    @FunctionalInterface
    private interface Transicao {
        void aplicar(Assinatura assinatura, OffsetDateTime agora, OffsetDateTime expiracao);
    }

    private AssinaturaAdministrativaResponse executar(Long id, ValidadeAssinaturaRequest requisicao, String acao,
            Transicao transicao) {
        return executarComando(id, requisicao.motivo(), requisicao.versao(), requisicao.expiraEm(), true, acao, transicao);
    }

    private AssinaturaAdministrativaResponse executar(Long id, AcaoAssinaturaRequest requisicao, String acao,
            Transicao transicao) {
        return executarComando(id, requisicao.motivo(), requisicao.versao(), null, false, acao, transicao);
    }

    private AssinaturaAdministrativaResponse executarComando(Long id, String motivo, Long versao,
            OffsetDateTime expiraEm, boolean exigirExpiracao, String acao, Transicao transicao) {
        UsuarioAutenticado ator = autorizacao.exigirSuperadmin();
        String motivoNormalizado = validarMotivo(motivo);
        Long versaoEsperada = validarVersao(versao);

        long atorId = ator.usuarioId();
        Usuario usuario = em.find(Usuario.class, atorId, LockModeType.PESSIMISTIC_WRITE);
        if (usuario == null) {
            throw new ExcecaoApi(HttpStatus.FORBIDDEN, "Ator nao encontrado.");
        }
        em.refresh(usuario);
        if (!usuario.isAtivo()) {
            throw new ExcecaoApi(HttpStatus.FORBIDDEN, "Ator inativo nao pode administrar a plataforma.");
        }
        ConcessaoPlataforma concessao = concessoes.bloquearPorUsuarioId(atorId).orElse(null);
        if (concessao == null || !concessao.isAtiva()) {
            throw new ExcecaoApi(HttpStatus.FORBIDDEN, "Permissao de plataforma revogada.", "PERMISSAO_PLATAFORMA_NEGADA");
        }
        em.refresh(concessao);
        if (!concessao.isAtiva()) {
            throw new ExcecaoApi(HttpStatus.FORBIDDEN, "Permissao de plataforma revogada.", "PERMISSAO_PLATAFORMA_NEGADA");
        }
        if (id == null || id <= 0) {
            throw new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, "Alvo invalido.");
        }
        Assinatura assinatura = assinaturas.bloquearPorId(id)
                .orElseThrow(() -> new ExcecaoApi(HttpStatus.NOT_FOUND, "Assinatura nao encontrada."));
        em.refresh(assinatura);
        if (!versaoEsperada.equals(assinatura.getVersao())) {
            throw new ExcecaoApi(HttpStatus.CONFLICT, "Versao divergente; recarregue o alvo antes de repetir.");
        }
        // O lock pode esperar: validar o vencimento contra o instante corrente, nao o inicio da requisicao.
        OffsetDateTime agora = regra.agora();
        OffsetDateTime expiracao = exigirExpiracao ? validarExpiracao(expiraEm, agora) : null;
        Long versaoAnterior = assinatura.getVersao();
        Map<String, Object> antes = dados(assinatura, versaoAnterior);
        transicao.aplicar(assinatura, agora, expiracao);
        Assinatura salvo = assinaturas.saveAndFlush(assinatura);
        AuditoriaPlataforma evento = new AuditoriaPlataforma(atorId, null, salvo.getEmpresa().getId(), salvo.getId(),
                null, acao, motivoNormalizado, agora, antes, dados(salvo, versaoAnterior + 1), versaoAnterior,
                versaoAnterior + 1);
        AuditoriaPlataforma gravado = auditoria.save(evento);
        // Falha de auditoria aborta a transacao; nao captura excecao que deve reverter a assinatura.
        em.flush();
        return resposta(salvo, gravado.getId(), agora);
    }

    private String validarMotivo(String motivo) {
        if (motivo == null || motivo.isBlank() || motivo.length() > MOTIVO_MAXIMO) {
            throw new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Motivo obrigatorio entre 1 e " + MOTIVO_MAXIMO + " caracteres.");
        }
        return motivo.strip();
    }

    private Long validarVersao(Long versao) {
        if (versao == null || versao < 0) {
            throw new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, "Versao nao informada ou invalida.");
        }
        return versao;
    }

    private OffsetDateTime validarExpiracao(OffsetDateTime expiraEm, OffsetDateTime agora) {
        if (expiraEm == null) {
            throw new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, "Expiracao obrigatoria e explicita.");
        }
        OffsetDateTime normalizada = expiraEm.withOffsetSameInstant(ZoneOffset.UTC);
        if (!normalizada.isAfter(agora)) {
            throw new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, "Expiracao deve ser futura.");
        }
        return normalizada;
    }

    private OffsetDateTime iniciarEm(Assinatura assinatura, OffsetDateTime agora) {
        OffsetDateTime inicio = assinatura.getIniciaEm();
        if (inicio == null) {
            return agora;
        }
        if (inicio.isAfter(agora)) {
            throw new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, "Inicio futuro nao permitido.");
        }
        return inicio;
    }

    private void exigirStatus(Assinatura assinatura, StatusAssinatura esperado, String acao) {
        if (assinatura.getStatus() != esperado) {
            throw new ExcecaoApi(HttpStatus.CONFLICT, "Transicao incompativel para " + acao + ".");
        }
    }

    private Map<String, Object> dados(Assinatura assinatura, Long versao) {
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("empresa_id", assinatura.getEmpresa().getId());
        dados.put("assinatura_id", assinatura.getId());
        dados.put("status", assinatura.getStatus().name().toLowerCase(Locale.ROOT));
        dados.put("inicia_em", data(assinatura.getIniciaEm()));
        dados.put("expira_em", data(assinatura.getExpiraEm()));
        dados.put("versao", versao);
        return dados;
    }

    private String data(OffsetDateTime valor) {
        return valor == null ? null : DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(valor);
    }

    private AssinaturaAdministrativaResponse resposta(Assinatura assinatura, Long auditoriaId, OffsetDateTime agora) {
        var empresa = assinatura.getEmpresa();
        var plano = assinatura.getPlano();
        boolean acesso = empresa.getStatus() == StatusEmpresa.ATIVA && regra.acessoPermitido(assinatura, agora);
        return new AssinaturaAdministrativaResponse(assinatura.getId(), empresa.getId(), empresa.getNome(),
                empresa.getStatus().getValorExterno(), plano.getId(), plano.getCodigo(),
                assinatura.getStatus().getValorExterno(), assinatura.getIniciaEm(), assinatura.getExpiraEm(), acesso,
                assinatura.getVersao(), auditoriaId);
    }
}

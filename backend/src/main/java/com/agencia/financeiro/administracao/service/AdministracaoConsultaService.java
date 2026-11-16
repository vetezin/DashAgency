package com.agencia.financeiro.administracao.service;

import com.agencia.financeiro.administracao.dao.AdministracaoConsultaRepository;
import com.agencia.financeiro.administracao.dao.AdministracaoConsultaRepository.Linha;
import com.agencia.financeiro.administracao.dto.*;
import com.agencia.financeiro.assinatura.enums.StatusAssinatura;
import com.agencia.financeiro.assinatura.service.AssinaturaService;
import com.agencia.financeiro.compartilhado.dto.PaginaResponse;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import com.agencia.financeiro.empresa.enums.StatusEmpresa;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AdministracaoConsultaService {
    private static final Set<String> ACOES = Set.of("ativar", "suspender", "reativar", "alterar_validade",
            "conceder_superadmin", "revogar_superadmin");
    private final AutorizacaoPlataformaService autorizacao;
    private final AdministracaoConsultaRepository consultas;
    private final AssinaturaService regra;

    public AdministracaoConsultaService(AutorizacaoPlataformaService autorizacao,
            AdministracaoConsultaRepository consultas, AssinaturaService regra) {
        this.autorizacao = autorizacao;
        this.consultas = consultas;
        this.regra = regra;
    }

    public PaginaResponse<EmpresaAdministrativaResponse> empresas(String busca, String statusEmpresa,
            String statusAssinatura, int pagina, int tamanho) {
        autorizacao.exigirSuperadmin();
        var paginacao = PaginaResponse.solicitar(pagina, tamanho);
        if (busca != null && busca.length() > 120) throw invalido("Busca excede 120 caracteres.");
        String padrao = busca == null || busca.isBlank() ? null : "%" + busca.strip().toLowerCase(Locale.ROOT)
                .replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        var agora = regra.agora();
        return PaginaResponse.dePagina(consultas.empresas(padrao, statusEmpresa(statusEmpresa),
                statusAssinatura(statusAssinatura), paginacao).map(l -> empresa(l, agora)));
    }

    public EmpresaAdministrativaResponse empresa(Long id) {
        autorizacao.exigirSuperadmin();
        exigirId(id);
        return empresa(consultas.empresa(id).orElseThrow(() -> ausente("Empresa")), regra.agora());
    }

    public PaginaResponse<AssinaturaAdministrativaResponse> assinaturas(Long empresaId, String status,
            int pagina, int tamanho) {
        autorizacao.exigirSuperadmin();
        var paginacao = PaginaResponse.solicitar(pagina, tamanho);
        if (empresaId != null) exigirId(empresaId);
        var agora = regra.agora();
        return PaginaResponse.dePagina(consultas.assinaturas(empresaId, statusAssinatura(status), paginacao)
                .map(l -> assinatura(l, agora)));
    }

    public AssinaturaAdministrativaResponse assinatura(Long id) {
        autorizacao.exigirSuperadmin();
        exigirId(id);
        return assinatura(consultas.assinatura(id).orElseThrow(() -> ausente("Assinatura")), regra.agora());
    }

    public PaginaResponse<AuditoriaPlataformaResponse> auditoria(Long empresaId, Long atorId, String acao,
            OffsetDateTime inicio, OffsetDateTime fim, int pagina, int tamanho) {
        autorizacao.exigirSuperadmin();
        var paginacao = PaginaResponse.solicitar(pagina, tamanho);
        if (empresaId != null) exigirId(empresaId);
        if (atorId != null) exigirId(atorId);
        if (acao != null && !ACOES.contains(acao)) throw invalido("Acao invalida.");
        if (inicio != null && fim != null && !fim.isAfter(inicio)) throw invalido("Intervalo invalido.");
        return PaginaResponse.dePagina(consultas.auditoria(empresaId, atorId, acao, utc(inicio), utc(fim), paginacao)
                .map(a -> new AuditoriaPlataformaResponse(a.getId(), a.getAtorUsuarioId(), a.getAtorOperacional(),
                        a.getEmpresaId(), a.getAssinaturaId(), a.getUsuarioAlvoId(), a.getAcao(), a.getMotivo(), utc(a.getOcorridoEm()),
                        a.getAntes(), a.getDepois(), a.getVersaoAnterior(), a.getVersaoPosterior())));
    }

    private EmpresaAdministrativaResponse empresa(Linha l, OffsetDateTime agora) {
        return new EmpresaAdministrativaResponse(l.getEmpresaId(), l.getEmpresaNome(),
                l.getEmpresaStatus().getValorExterno(), l.getAssinaturaId() == null ? null : assinatura(l, agora));
    }

    private AssinaturaAdministrativaResponse assinatura(Linha l, OffsetDateTime agora) {
        boolean acesso = l.getEmpresaStatus() == StatusEmpresa.ATIVA
                && regra.acessoPermitido(l.getAssinaturaStatus(), l.getIniciaEm(), l.getExpiraEm(), agora);
        return new AssinaturaAdministrativaResponse(l.getAssinaturaId(), l.getEmpresaId(), l.getEmpresaNome(),
                l.getEmpresaStatus().getValorExterno(), l.getPlanoId(), l.getPlanoCodigo(),
                l.getAssinaturaStatus().getValorExterno(), utc(l.getIniciaEm()), utc(l.getExpiraEm()), acesso,
                l.getVersao(), null);
    }

    private StatusEmpresa statusEmpresa(String valor) {
        if (valor == null) return null;
        return Arrays.stream(StatusEmpresa.values()).filter(s -> s.getValorExterno().equals(valor)).findFirst()
                .orElseThrow(() -> invalido("Status de empresa invalido."));
    }

    private StatusAssinatura statusAssinatura(String valor) {
        if (valor == null) return null;
        return Arrays.stream(StatusAssinatura.values()).filter(s -> s.getValorExterno().equals(valor)).findFirst()
                .orElseThrow(() -> invalido("Status de assinatura invalido."));
    }

    private void exigirId(Long id) {
        if (id == null || id <= 0) throw invalido("Identificador invalido.");
    }

    private OffsetDateTime utc(OffsetDateTime valor) {
        return valor == null ? null : valor.withOffsetSameInstant(ZoneOffset.UTC);
    }

    private ExcecaoApi invalido(String mensagem) { return new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, mensagem); }
    private ExcecaoApi ausente(String alvo) { return new ExcecaoApi(HttpStatus.NOT_FOUND, alvo + " nao encontrada."); }
}

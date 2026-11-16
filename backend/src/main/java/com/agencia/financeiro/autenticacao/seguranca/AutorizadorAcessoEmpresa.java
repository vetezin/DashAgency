package com.agencia.financeiro.autenticacao.seguranca;

import com.agencia.financeiro.administracao.service.AutorizacaoPlataformaService;
import com.agencia.financeiro.assinatura.service.AssinaturaService;
import com.agencia.financeiro.empresa.dao.EmpresaRepository;
import com.agencia.financeiro.empresa.enums.StatusEmpresa;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;

@Component
public class AutorizadorAcessoEmpresa {
    private static final Logger log = LoggerFactory.getLogger(AutorizadorAcessoEmpresa.class);
    private final EmpresaRepository empresas;
    private final AssinaturaService assinaturas;
    private final AutorizacaoPlataformaService plataforma;

    public AutorizadorAcessoEmpresa(EmpresaRepository empresas, AssinaturaService assinaturas,
            AutorizacaoPlataformaService plataforma) {
        this.empresas = empresas;
        this.assinaturas = assinaturas;
        this.plataforma = plataforma;
    }

    public AuthorizationDecision exigirConcessaoPlataforma(Supplier<Authentication> autenticacao,
            RequestAuthorizationContext contexto) {
        UsuarioAutenticado usuario = usuario(autenticacao);
        if (usuario == null) return new AuthorizationDecision(false);
        try {
            return plataforma.possuiSuperadmin(usuario.usuarioId()) ? new AuthorizationDecision(true)
                    : new Negacao(403, "PERMISSAO_PLATAFORMA_NEGADA", "Permissao de plataforma negada.");
        } catch (RuntimeException falha) {
            return indisponivel(falha);
        }
    }

    public AuthorizationDecision exigirAssinaturaAtiva(Supplier<Authentication> autenticacao,
            RequestAuthorizationContext contexto) {
        UsuarioAutenticado usuario = usuario(autenticacao);
        if (usuario == null) return new AuthorizationDecision(false);
        try {
            var empresa = empresas.findById(usuario.empresaId()).orElse(null);
            if (empresa == null || empresa.getStatus() != StatusEmpresa.ATIVA) return bloqueada("empresa_inativa");
            var assinatura = assinaturas.obterContexto(empresa);
            if (assinatura == null) return bloqueada("ausente");
            if (assinatura.acessoPermitido()) return new AuthorizationDecision(true);
            String motivo = switch (assinatura.status()) {
                case "pendente" -> "pendente";
                case "suspenso" -> "suspensa";
                case "cancelado" -> "cancelada";
                case "avaliacao" -> "avaliacao";
                case "expirado" -> "vencida";
                default -> assinatura.expiraEm() != null && !assinaturas.agora().isBefore(assinatura.expiraEm())
                        ? "vencida" : "nao_iniciada";
            };
            return bloqueada(motivo);
        } catch (RuntimeException falha) {
            return indisponivel(falha);
        }
    }

    private UsuarioAutenticado usuario(Supplier<Authentication> autenticacao) {
        Authentication atual = autenticacao.get();
        return atual != null && atual.isAuthenticated() && atual.getPrincipal() instanceof UsuarioAutenticado usuario
                ? usuario : null;
    }

    private Negacao bloqueada(String motivo) {
        return new Negacao(403, "ASSINATURA_BLOQUEADA", motivo);
    }

    private Negacao indisponivel(RuntimeException falha) {
        log.error("Falha ao consultar politica de acesso. Tipo {}", falha.getClass().getName());
        return new Negacao(503, "SERVICO_INDISPONIVEL", "Nao foi possivel verificar a permissao de acesso.");
    }

    public static final class Negacao extends AuthorizationDecision {
        private final int status;
        private final String codigo;
        private final String detalhe;

        public Negacao(int status, String codigo, String detalhe) {
            super(false);
            this.status = status;
            this.codigo = codigo;
            this.detalhe = detalhe;
        }

        public int status() { return status; }
        public String codigo() { return codigo; }
        public String detalhe() { return detalhe; }
    }
}

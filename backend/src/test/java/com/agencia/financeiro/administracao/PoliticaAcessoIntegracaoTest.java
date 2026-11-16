package com.agencia.financeiro.administracao;

import com.agencia.financeiro.administracao.dao.ConcessaoPlataformaRepository;
import com.agencia.financeiro.administracao.model.ConcessaoPlataforma;
import com.agencia.financeiro.administracao.service.AutorizacaoPlataformaService;
import com.agencia.financeiro.assinatura.dao.AssinaturaRepository;
import com.agencia.financeiro.assinatura.enums.StatusAssinatura;
import com.agencia.financeiro.assinatura.model.Assinatura;
import com.agencia.financeiro.assinatura.service.AssinaturaService;
import com.agencia.financeiro.autenticacao.configuracao.ConfiguracaoSeguranca;
import com.agencia.financeiro.autenticacao.seguranca.*;
import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.compartilhado.exception.*;
import com.agencia.financeiro.empresa.dao.EmpresaRepository;
import com.agencia.financeiro.empresa.enums.StatusEmpresa;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.plano.model.Plano;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = PoliticaAcessoIntegracaoTest.Sonda.class,
        properties = "app.security.jwt-secret-key=teste-politica-chave-com-mais-de-32-bytes")
@Import({ConfiguracaoSeguranca.class, AutorizadorAcessoEmpresa.class, AssinaturaService.class,
        AutorizacaoPlataformaService.class, UsuarioAutenticadoService.class,
        PoliticaAcessoIntegracaoTest.Sonda.class})
class PoliticaAcessoIntegracaoTest {
    @Autowired MockMvc mvc;
    @Autowired JwtEncoder encoder;
    @MockitoBean ConversorAutenticacaoUsuario conversor;
    @MockitoBean EmpresaRepository empresas;
    @MockitoBean AssinaturaRepository assinaturas;
    @MockitoBean ConcessaoPlataformaRepository concessoes;
    Empresa empresa;
    Assinatura assinatura;
    String token;

    @BeforeEach void preparar() {
        empresa = new Empresa(); empresa.setId(1L);
        Plano plano = new Plano(); plano.setId(1L); plano.setCodigo("teste"); plano.setNome("Teste");
        assinatura = new Assinatura(); assinatura.setEmpresa(empresa); assinatura.setPlano(plano);
        assinatura.setStatus(StatusAssinatura.PENDENTE);
        when(empresas.findById(1L)).thenReturn(Optional.of(empresa));
        when(assinaturas.buscarPorEmpresaId(1L)).thenReturn(Optional.of(assinatura));
        when(conversor.convert(any())).thenReturn(new UsernamePasswordAuthenticationToken(
                new UsuarioAutenticado(10L, 1L, "proprietario"), "", List.of()));
        token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),
                JwtClaimsSet.builder().subject("10").issuedAt(Instant.now())
                        .expiresAt(Instant.now().plusSeconds(600)).build())).getTokenValue();
    }

    @Test void matrizNegocioMetodosEAliasesBloqueiaAntesDoController() throws Exception {
        for (String familia : List.of("clientes", "clients", "categorias", "categories", "projetos", "projects",
                "orcamentos", "budgets", "receitas", "revenues", "despesas", "expenses", "servicos")) {
            for (String operacao : List.of("GET:", "POST:", "GET:/1", "PUT:/1", "PATCH:/1/status")) {
                String[] partes = operacao.split(":", -1);
                negar(partes[0], "/api/" + familia + partes[1], "ASSINATURA_BLOQUEADA");
            }
            if (List.of("receitas", "revenues", "despesas", "expenses").contains(familia)) {
                for (String alias : List.of("grupos", "groups")) negar("DELETE", "/api/" + familia + "/" + alias + "/00000000-0000-0000-0000-000000000001", "ASSINATURA_BLOQUEADA");
            } else if (!familia.equals("servicos")) negar("DELETE", "/api/" + familia + "/1", "ASSINATURA_BLOQUEADA");
        }
        negar("GET", "/api/painel/resumo", "ASSINATURA_BLOQUEADA");
        negar("GET", "/api/dashboard/overview", "ASSINATURA_BLOQUEADA");
    }

    @Test void inventarioRealDeControllersPermaneceClassificado() throws Exception {
        var scanner = new org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new org.springframework.core.type.filter.AnnotationTypeFilter(RestController.class));
        int negocio = 0;
        for (var componente : scanner.findCandidateComponents("com.agencia.financeiro")) {
            Class<?> tipo = Class.forName(componente.getBeanClassName());
            if (tipo == Sonda.class) continue;
            RequestMapping base = org.springframework.core.annotation.AnnotatedElementUtils.findMergedAnnotation(tipo, RequestMapping.class);
            String[] bases = base == null ? new String[]{""} : base.value();
            for (var metodo : tipo.getDeclaredMethods()) {
                RequestMapping mapping = org.springframework.core.annotation.AnnotatedElementUtils.findMergedAnnotation(metodo, RequestMapping.class);
                if (mapping == null) continue;
                String[] sufixos = mapping.value().length == 0 ? new String[]{""} : mapping.value();
                for (String prefixo : bases) for (String sufixo : sufixos) {
                    String rota = (prefixo + sufixo).replaceAll("\\{[^}]+\\}", "1");
                    boolean publico = Set.of("/", "/api/saude", "/api/health", "/api/autenticacao/entrar",
                            "/api/autenticacao/cadastrar-empresa", "/api/auth/login", "/api/auth/register-company").contains(rota);
                    boolean contexto = Set.of("/api/autenticacao/usuario-atual", "/api/auth/me", "/api/usuario/preferencias",
                            "/api/empresas/atual", "/api/companies/me").contains(rota);
                    for (RequestMethod verbo : mapping.method()) {
                        if (publico || contexto) {
                            mvc.perform(request(org.springframework.http.HttpMethod.valueOf(verbo.name()), rota)
                                    .header("Authorization", "Bearer " + token)).andExpect(status().isOk());
                        } else {
                            negar(verbo.name(), rota, rota.startsWith("/api/administracao/")
                                    ? "PERMISSAO_PLATAFORMA_NEGADA" : "ASSINATURA_BLOQUEADA");
                            negocio++;
                        }
                    }
                }
            }
        }
        assertTrue(negocio > 80, "Inventario real de negocio/admin nao pode ficar vazio");
    }

    @Test void contextoPermaneceDisponivelSemConsultarAssinatura() throws Exception {
        for (String rota : List.of("/api/autenticacao/usuario-atual", "/api/auth/me", "/api/usuario/preferencias",
                "/api/empresas/atual", "/api/companies/me")) {
            mvc.perform(get(rota).header("Authorization", "Bearer " + token)).andExpect(status().isOk());
            mvc.perform(get(rota)).andExpect(status().isUnauthorized());
        }
        for (String rota : List.of("/api/usuario/preferencias", "/api/empresas/atual", "/api/companies/me"))
            mvc.perform(put(rota).header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        for (String rota : List.of("/api/empresas/atual", "/api/companies/me"))
            mvc.perform(delete(rota).header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        verifyNoInteractions(empresas, assinaturas, concessoes);
    }

    @Test void publicasPreservadas() throws Exception {
        for (String rota : List.of("/", "/api/saude", "/api/health", "/docs", "/docs/index", "/swagger-ui/index.html", "/openapi.json"))
            mvc.perform(get(rota)).andExpect(status().isOk());
        for (String rota : List.of("/api/autenticacao/entrar", "/api/autenticacao/cadastrar-empresa", "/api/auth/login", "/api/auth/register-company"))
            mvc.perform(post(rota)).andExpect(status().isOk());
        verifyNoInteractions(empresas, assinaturas, concessoes);
    }

    @Test void administracaoConsultaConcessaoVivaSemBypassFinanceiro() throws Exception {
        List<String> leituras = List.of("empresas", "empresas/99", "assinaturas", "assinaturas/99", "auditoria");
        for (String rota : leituras) {
            mvc.perform(get("/api/administracao/" + rota)).andExpect(status().isUnauthorized());
            negar("GET", "/api/administracao/" + rota, "PERMISSAO_PLATAFORMA_NEGADA");
        }
        for (String acao : List.of("ativar", "suspender", "reativar", "validade")) {
            mvc.perform(post("/api/administracao/assinaturas/99/" + acao)).andExpect(status().isUnauthorized());
            negar("POST", "/api/administracao/assinaturas/99/" + acao, "PERMISSAO_PLATAFORMA_NEGADA");
        }
        when(concessoes.buscarAtivaPorUsuarioId(10L)).thenReturn(Optional.of(mock(ConcessaoPlataforma.class)));
        for (String rota : leituras)
            mvc.perform(get("/api/administracao/" + rota).header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        for (String acao : List.of("ativar", "suspender", "reativar", "validade"))
            mvc.perform(post("/api/administracao/assinaturas/99/" + acao)
                    .header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        verifyNoInteractions(empresas, assinaturas);
        negar("GET", "/api/clientes?empresa_id=99", "ASSINATURA_BLOQUEADA");
        verify(empresas).findById(1L);
        verify(empresas, never()).findById(99L);
        when(concessoes.buscarAtivaPorUsuarioId(10L)).thenReturn(Optional.empty());
        negar("GET", "/api/administracao/empresas/99", "PERMISSAO_PLATAFORMA_NEGADA");
    }

    @Test void mesmoJwtPerdeNegocioNaProximaRequisicao() throws Exception {
        assinatura.setStatus(StatusAssinatura.ATIVA);
        mvc.perform(get("/api/clientes").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        assinatura.setStatus(StatusAssinatura.SUSPENSA);
        negar("GET", "/api/clientes", "ASSINATURA_BLOQUEADA");
        verify(assinaturas, times(2)).buscarPorEmpresaId(1L);
    }

    @Test void estadosBloqueadosENullLegado() throws Exception {
        for (StatusAssinatura estado : StatusAssinatura.values()) {
            assinatura.setStatus(estado);
            mvc.perform(get("/api/clientes").header("Authorization", "Bearer " + token))
                    .andExpect(status().is(estado == StatusAssinatura.ATIVA ? 200 : 403));
        }
        assinatura.setStatus(StatusAssinatura.ATIVA);
        assinatura.setExpiraEm(OffsetDateTime.now().minusSeconds(1));
        negar("GET", "/api/clientes", "ASSINATURA_BLOQUEADA");
        assinatura.setExpiraEm(null); assinatura.setIniciaEm(OffsetDateTime.now().plusDays(1));
        negar("GET", "/api/clientes", "ASSINATURA_BLOQUEADA");
        assinatura.setIniciaEm(null); empresa.setStatus(StatusEmpresa.INATIVA);
        negar("GET", "/api/clientes", "ASSINATURA_BLOQUEADA");
        empresa.setStatus(StatusEmpresa.ATIVA);
        when(assinaturas.buscarPorEmpresaId(1L)).thenReturn(Optional.empty());
        negar("GET", "/api/clientes", "ASSINATURA_BLOQUEADA");
    }

    @Test void fallbackFechadoNaoVira404NemFalso401() throws Exception {
        mvc.perform(get("/api/missing-route")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/missing-route").header("Authorization", "Bearer " + token)).andExpect(status().isForbidden());
        mvc.perform(get("/api/clientes")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/clientes").header("Authorization", "Bearer invalido")).andExpect(status().isUnauthorized());
    }

    @Test void bancoIndisponivelFechaCom503() throws Exception {
        when(empresas.findById(1L)).thenThrow(new DataAccessResourceFailureException("indisponivel"));
        mvc.perform(get("/api/clientes").header("Authorization", "Bearer " + token))
                .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.codigo").value("SERVICO_INDISPONIVEL"));
        when(concessoes.buscarAtivaPorUsuarioId(10L)).thenThrow(new DataAccessResourceFailureException("indisponivel"));
        mvc.perform(get("/api/administracao/empresas").header("Authorization", "Bearer " + token))
                .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.codigo").value("SERVICO_INDISPONIVEL"));
    }

    @Test void adviceMantemEnvelopeLegadoETipado() throws Exception {
        mvc.perform(get("/api/auth/me?erro=tipado").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.detalhe").value("negado"))
                .andExpect(jsonPath("$.codigo").value("PERMISSAO_PLATAFORMA_NEGADA"));
        mvc.perform(get("/api/auth/me?erro=legado").header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.detalhe").value("conflito"))
                .andExpect(jsonPath("$.codigo").doesNotExist());
    }

    private void negar(String metodo, String rota, String codigo) throws Exception {
        mvc.perform(request(org.springframework.http.HttpMethod.valueOf(metodo), rota)
                .header("Authorization", "Bearer " + token)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value(codigo)).andExpect(jsonPath("$.detalhe").isNotEmpty());
    }

    // Sonda isola a cadeia real de seguranca dos servicos de negocio e nao conecta em banco.
    @RestController
    static class Sonda {
        @RequestMapping("/**")
        Map<String, String> executar(@RequestParam(required = false) String erro) {
            if ("tipado".equals(erro)) throw new ExcecaoApi(HttpStatus.FORBIDDEN, "negado", "PERMISSAO_PLATAFORMA_NEGADA");
            if ("legado".equals(erro)) throw new ExcecaoApi(HttpStatus.CONFLICT, "conflito");
            return Map.of("resultado", "permitido");
        }
    }
}

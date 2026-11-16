package com.agencia.financeiro.administracao;

import com.agencia.financeiro.administracao.controller.*;
import com.agencia.financeiro.administracao.dao.*;
import com.agencia.financeiro.administracao.dao.AdministracaoConsultaRepository.Linha;
import com.agencia.financeiro.administracao.dto.*;
import com.agencia.financeiro.administracao.model.*;
import com.agencia.financeiro.administracao.service.*;
import com.agencia.financeiro.assinatura.dao.AssinaturaRepository;
import com.agencia.financeiro.assinatura.enums.StatusAssinatura;
import com.agencia.financeiro.assinatura.service.AssinaturaService;
import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.compartilhado.exception.*;
import com.agencia.financeiro.empresa.enums.StatusEmpresa;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.Query;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AdministracaoConsultaTest {
    final OffsetDateTime agora = OffsetDateTime.parse("2026-11-12T12:00:00Z");
    final AutorizacaoPlataformaService autorizacao = mock(AutorizacaoPlataformaService.class);
    final AdministracaoConsultaRepository consultas = mock(AdministracaoConsultaRepository.class);
    final AssinaturaRepository assinaturas = mock(AssinaturaRepository.class);
    final ConcessaoPlataformaRepository concessoes = mock(ConcessaoPlataformaRepository.class);
    final AuditoriaPlataformaRepository eventos = mock(AuditoriaPlataformaRepository.class);
    final EntityManager em = mock(EntityManager.class);
    final AssinaturaService regra = new AssinaturaService(assinaturas, Clock.fixed(agora.toInstant(), ZoneOffset.UTC));
    final AdministracaoConsultaService servico = new AdministracaoConsultaService(autorizacao, consultas, regra);
    final AdministracaoAssinaturaService comandos = new AdministracaoAssinaturaService(autorizacao, concessoes,
            assinaturas, eventos, em, regra);
    MockMvc mvc;

    @BeforeEach void preparar() {
        when(autorizacao.exigirSuperadmin()).thenReturn(new UsuarioAutenticado(10L, 1L, "owner"));
        mvc = MockMvcBuilders.standaloneSetup(new AdministracaoEmpresaController(servico),
                new AdministracaoAssinaturaController(servico, comandos), new AdministracaoAuditoriaController(servico))
                .setControllerAdvice(new TratadorExcecoesApi()).build();
    }

    @ParameterizedTest @ValueSource(ints = {401, 403})
    void todosEndpointsAutorizamAntesDoAlvo(int status) throws Exception {
        when(autorizacao.exigirSuperadmin()).thenThrow(new ExcecaoApi(HttpStatus.valueOf(status), "negado"));
        for (String rota : List.of("/empresas", "/empresas/99", "/assinaturas", "/assinaturas/99", "/auditoria")) {
            mvc.perform(get("/api/administracao" + rota)).andExpect(status().is(status));
        }
        for (String acao : List.of("ativar", "suspender", "reativar", "validade")) {
            mvc.perform(post("/api/administracao/assinaturas/99/" + acao).contentType("application/json")
                    .content("{\"motivo\":\"Teste\",\"versao\":0,\"expira_em\":\"2026-12-12T12:00:00Z\"}"))
                    .andExpect(status().is(status));
        }
        verifyNoInteractions(consultas, assinaturas, concessoes, eventos, em);
    }

    Linha linha() {
        Linha l = mock(Linha.class);
        when(l.getEmpresaId()).thenReturn(30L); when(l.getEmpresaNome()).thenReturn("Alvo");
        when(l.getEmpresaStatus()).thenReturn(StatusEmpresa.ATIVA); when(l.getAssinaturaId()).thenReturn(20L);
        when(l.getAssinaturaStatus()).thenReturn(StatusAssinatura.ATIVA); when(l.getPlanoId()).thenReturn(40L);
        when(l.getPlanoCodigo()).thenReturn("inicial"); when(l.getVersao()).thenReturn(3L);
        return l;
    }

    @Test void paginaUmLimiteBuscaLiteralEFiltrosEstritos() {
        var page = PageRequest.of(0, 100);
        Linha l = linha();
        when(consultas.empresas("%a!%!_!!%", StatusEmpresa.ATIVA, StatusAssinatura.ATIVA, page))
                .thenReturn(new PageImpl<>(List.of(l), page, 1));
        var resultado = servico.empresas(" A%_! ", "ativo", "ativo", 1, 100);
        assertEquals(1, resultado.pagina()); assertEquals(100, resultado.tamanho());
        assertTrue(resultado.itens().getFirst().assinatura().acessoPermitido());
        assertEquals(3L, resultado.itens().getFirst().assinatura().versao());
        verify(consultas).empresas("%a!%!_!!%", StatusEmpresa.ATIVA, StatusAssinatura.ATIVA, page);
    }

    @Test void filtrosInvalidosNaoConsultamBanco() {
        List<Runnable> invalidos = List.of(
                () -> servico.empresas(null,null,null,0,20), () -> servico.empresas(null,null,null,1,101),
                () -> servico.empresas("x".repeat(121),null,null,1,20),
                () -> servico.empresas(null,"active",null,1,20), () -> servico.empresas(null,null,"todos",1,20),
                () -> servico.assinaturas(-1L,null,1,20), () -> servico.assinaturas(null,"qualquer",1,20),
                () -> servico.auditoria(null,null,"apagar",null,null,1,20),
                () -> servico.auditoria(null,0L,null,null,null,1,20),
                () -> servico.auditoria(null,null,null,agora,agora,1,20));
        for (Runnable acao : invalidos) assertEquals(422, assertThrows(ExcecaoApi.class, acao::run).getStatus().value());
        verifyNoInteractions(consultas);
    }

    @Test void detalheRegraTemporalEmpresaInativaENullLegado() {
        Linha l = linha(); when(consultas.assinatura(20L)).thenReturn(Optional.of(l));
        assertTrue(servico.assinatura(20L).acessoPermitido());
        when(l.getExpiraEm()).thenReturn(agora); assertFalse(servico.assinatura(20L).acessoPermitido());
        when(l.getExpiraEm()).thenReturn(agora.plusNanos(1)); assertTrue(servico.assinatura(20L).acessoPermitido());
        when(l.getIniciaEm()).thenReturn(agora.plusNanos(1)); assertFalse(servico.assinatura(20L).acessoPermitido());
        when(l.getIniciaEm()).thenReturn(null); when(l.getEmpresaStatus()).thenReturn(StatusEmpresa.INATIVA);
        assertFalse(servico.assinatura(20L).acessoPermitido());
        when(l.getEmpresaStatus()).thenReturn(StatusEmpresa.ATIVA); when(l.getAssinaturaStatus()).thenReturn(StatusAssinatura.SUSPENSA);
        assertFalse(servico.assinatura(20L).acessoPermitido());
    }

    @Test void empresaSemAssinaturaENaoEncontrados() {
        Linha l = linha(); when(l.getAssinaturaId()).thenReturn(null);
        when(consultas.empresa(30L)).thenReturn(Optional.of(l)); assertNull(servico.empresa(30L).assinatura());
        assertEquals(404, assertThrows(ExcecaoApi.class, () -> servico.empresa(99L)).getStatus().value());
        assertEquals(404, assertThrows(ExcecaoApi.class, () -> servico.assinatura(99L)).getStatus().value());
    }

    @Test void httpPaginadoSemDadosPessoaisOuFinanceiros() throws Exception {
        var page = PageRequest.of(0,20);
        Linha l = linha();
        when(consultas.empresas(null,null,null,page)).thenReturn(new PageImpl<>(List.of(l),page,1));
        String json = mvc.perform(get("/api/administracao/empresas")).andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1)).andExpect(jsonPath("$.itens[0].assinatura.versao").value(3))
                .andReturn().getResponse().getContentAsString();
        for (String proibido : List.of("email","cnpj","telefone","preco","saldo","senha","receita","despesa"))
            assertFalse(json.contains(proibido), proibido);
    }

    @Test void auditoriaPreservaAlvoOperacionalENormalizaIntervalo() throws Exception {
        var a = new AuditoriaPlataforma(null,"operador",null,null,15L,"conceder_superadmin","Teste",agora,
                Map.of("usuario_id",15L,"ativa",false),Map.of("usuario_id",15L,"ativa",true),null,null);
        var page = PageRequest.of(1,20);
        when(consultas.auditoria(null,null,"conceder_superadmin",agora,agora.plusDays(1),page))
                .thenReturn(new PageImpl<>(List.of(a),page,21));
        var resposta = servico.auditoria(null,null,"conceder_superadmin",agora.withOffsetSameInstant(ZoneOffset.ofHours(-3)),
                agora.plusDays(1),2,20);
        var json = new ObjectMapper().findAndRegisterModules().valueToTree(resposta.itens().getFirst());
        assertEquals(15L,json.path("usuario_alvo_id").asLong());
    }

    @Test void jpqlCompilaComMapeamentoRealSemConexaoBanco() throws Exception {
        var configuracao = new org.hibernate.cfg.Configuration();
        configuracao.setProperty("hibernate.dialect", "org.hibernate.dialect.PostgreSQLDialect");
        configuracao.setProperty("hibernate.boot.allow_jdbc_metadata_access", "false");
        configuracao.setProperty("hibernate.hbm2ddl.auto", "none");
        configuracao.setProperty("hibernate.connection.provider_class",
                "org.hibernate.engine.jdbc.connections.internal.UserSuppliedConnectionProviderImpl");
        var scanner = new org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new org.springframework.core.type.filter.AnnotationTypeFilter(jakarta.persistence.Entity.class));
        for (var entidade : scanner.findCandidateComponents("com.agencia.financeiro")) {
            configuracao.addAnnotatedClass(Class.forName(entidade.getBeanClassName()));
        }
        try (var fabrica = configuracao.buildSessionFactory(); var sessao = fabrica.openSession()) {
            for (var metodo : AdministracaoConsultaRepository.class.getDeclaredMethods()) {
                Query q = metodo.getAnnotation(Query.class); if (q == null) continue;
                assertDoesNotThrow(() -> sessao.createQuery(q.value()), metodo.getName());
                if (!q.countQuery().isBlank()) assertDoesNotThrow(() -> sessao.createQuery(q.countQuery()), metodo.getName());
            }
        }
    }

    @Test void consultasDeclaramOrdemTotalECountSemEntidadesPessoais() {
        for (var metodo : AdministracaoConsultaRepository.class.getDeclaredMethods()) {
            Query q = metodo.getAnnotation(Query.class); if (q == null) continue;
            if (metodo.getReturnType() == Page.class) {
                assertFalse(q.countQuery().isBlank());
                assertTrue(q.value().contains(metodo.getName().equals("auditoria")
                        ? "order by a.ocorridoEm desc, a.id desc" : "order by "));
            }
            assertFalse(q.value().contains("e.email")); assertFalse(q.value().contains("p.preco"));
        }
    }
}

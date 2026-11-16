package com.agencia.financeiro.agenda;

import com.agencia.financeiro.agenda.dao.CompromissoRepository;
import com.agencia.financeiro.agenda.dto.CompromissoRequest;
import com.agencia.financeiro.agenda.enums.TipoCompromisso;
import com.agencia.financeiro.agenda.model.Compromisso;
import com.agencia.financeiro.agenda.service.AgendaService;
import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.cliente.model.Cliente;
import com.agencia.financeiro.cliente.service.ClienteService;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.empresa.service.EmpresaService;
import com.agencia.financeiro.projeto.model.Projeto;
import com.agencia.financeiro.projeto.service.ProjetoService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AgendaServiceTest {
    CompromissoRepository compromissos = mock(CompromissoRepository.class);
    ClienteService clientes = mock(ClienteService.class);
    ProjetoService projetos = mock(ProjetoService.class);
    EmpresaService empresas = mock(EmpresaService.class);
    Clock relogio = Clock.fixed(Instant.parse("2026-11-15T01:30:00Z"), ZoneOffset.UTC);
    AgendaService service = new AgendaService(compromissos, clientes, projetos, empresas, new UsuarioAutenticadoService(), relogio);
    Empresa empresa;
    @BeforeEach void preparar() {
        autenticar("owner", 1L);
        empresa = new Empresa(); empresa.setId(1L);
        when(empresas.obterReferencia(1L)).thenReturn(empresa);
        when(compromissos.saveAndFlush(any())).thenAnswer(i -> { Compromisso c = i.getArgument(0); c.setId(10L); return c; });
    }
    @AfterEach void limpar() { SecurityContextHolder.clearContext(); }
    void autenticar(String perfil, Long empresaId) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new UsuarioAutenticado(2L, empresaId, perfil), "", List.of()));
    }
    CompromissoRequest request() {
        var r = new CompromissoRequest(); r.setTitulo("Reuniao"); r.setData(LocalDate.of(2026, 11, 14));
        r.setHoraInicio(LocalTime.of(9, 0)); r.setHoraFim(LocalTime.of(10, 0));
        r.setDiaInteiro(false); r.setTipo(TipoCompromisso.REUNIAO); return r;
    }
    @Test void rejeitaCriacaoEmDataPassadaSemPersistir() {
        var r = request(); r.setData(LocalDate.of(2000, 1, 1));
        var falha = assertThrows(ExcecaoApi.class, () -> service.criar(r));
        assertEquals(422, falha.getStatus().value());
        assertEquals("Nao e permitido criar compromisso em data anterior a hoje.", falha.getMessage());
        verify(compromissos, never()).saveAndFlush(any());
    }
    @Test void permiteHojeEFuturoNoFusoDaEmpresa() {
        for (LocalDate data : List.of(LocalDate.of(2026, 11, 14), LocalDate.of(2026, 11, 15))) {
            var r = request(); r.setData(data);
            assertEquals(data, service.criar(r).data());
        }
    }
    @Test void usaFusoCadastradoNaEmpresaParaRejeitarOntem() {
        empresa.setFusoHorario("Asia/Tokyo");
        erro(422, () -> service.criar(request()));
        verify(compromissos, never()).saveAndFlush(any());
        var r = request(); r.setData(LocalDate.of(2026, 11, 15));
        assertEquals(r.getData(), service.criar(r).data());
    }
    @Test void fusoAusenteUsaUtcSemDependerDoFusoDoRelogio() {
        service = new AgendaService(compromissos, clientes, projetos, empresas, new UsuarioAutenticadoService(),
                relogio.withZone(java.time.ZoneId.of("America/Rio_Branco")));
        for (String fuso : new String[] {null, "", "  "}) {
            empresa.setFusoHorario(fuso);
            erro(422, () -> service.criar(request()));
            var r = request(); r.setData(LocalDate.of(2026, 11, 15));
            assertEquals(r.getData(), service.criar(r).data());
        }
    }
    @Test void criaComEmpresaDaSessaoESemVinculos() {
        var result = service.criar(request());
        assertEquals("Reuniao", result.titulo()); assertEquals(10L, result.id());
        var captor = org.mockito.ArgumentCaptor.forClass(Compromisso.class);
        verify(compromissos).saveAndFlush(captor.capture()); assertSame(empresa, captor.getValue().getEmpresa());
        assertNull(result.clienteId()); assertNull(result.projetoId());
    }
    @Test void diaInteiroNormalizaHorariosParaNull() {
        var r = request(); r.setDiaInteiro(true);
        var result = service.criar(r); assertTrue(result.diaInteiro());
        assertNull(result.horaInicio()); assertNull(result.horaFim());
    }
    @Test void rejeitaFimIgualAnteriorEMeiaNoiteEHorarioAusente() {
        for (LocalTime fim : List.of(LocalTime.of(9, 0), LocalTime.of(8, 0), LocalTime.MIDNIGHT)) {
            var r = request(); r.setHoraFim(fim); erro(422, () -> service.criar(r));
        }
        var r = request(); r.setHoraInicio(null); erro(422, () -> service.criar(r));
        r.setHoraInicio(LocalTime.of(9, 0)); r.setHoraFim(null); erro(422, () -> service.criar(r));
        verify(compromissos, never()).saveAndFlush(any());
    }
    @Test void projetoExigeClienteEVinculoCorreto() {
        var r = request(); r.setProjetoId(4L); erro(422, () -> service.criar(r));
        Cliente cliente = new Cliente(); cliente.setId(3L); cliente.setEmpresa(empresa); cliente.setNome("Cliente");
        Cliente outro = new Cliente(); outro.setId(8L); outro.setEmpresa(empresa);
        Projeto projeto = new Projeto(); projeto.setId(4L); projeto.setEmpresa(empresa); projeto.setCliente(outro);
        when(clientes.validarVinculo(3L, 1L)).thenReturn(cliente);
        when(projetos.validarVinculoFinanceiro(4L, 1L)).thenReturn(projeto);
        r.setClienteId(3L); erro(422, () -> service.criar(r));
        projeto.setCliente(cliente); projeto.setNome("Projeto");
        var result = service.criar(r); assertEquals(3L, result.clienteId()); assertEquals("Projeto", result.projetoNome());
    }
    @Test void clienteEProjetoDeOutroTenantNaoSaoAceitos() {
        var r = request(); r.setClienteId(99L);
        when(clientes.validarVinculo(99L, 1L)).thenThrow(new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, "Cliente nao encontrado nesta empresa."));
        erro(422, () -> service.criar(r));
        r.setClienteId(3L); r.setProjetoId(99L);
        when(clientes.validarVinculo(3L, 1L)).thenReturn(new Cliente());
        when(projetos.validarVinculoFinanceiro(99L, 1L)).thenThrow(new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, "Projeto nao encontrado nesta empresa."));
        erro(422, () -> service.criar(r)); verify(compromissos, never()).saveAndFlush(any());
    }
    @Test void buscarAtualizarExcluirOcultamOutroTenant() {
        when(compromissos.buscarPorIdEEmpresaId(8L, 1L)).thenReturn(Optional.empty());
        erro(404, () -> service.buscar(8L)); erro(404, () -> service.atualizar(8L, request())); erro(404, () -> service.excluir(8L));
        verify(compromissos, never()).delete(any()); verify(compromissos, never()).saveAndFlush(any());
    }
    @Test void listaIntervaloInclusivoSempreFiltradoPorEmpresa() {
        var inicio = LocalDate.of(2026, 11, 1); var fim = inicio.plusDays(29);
        when(compromissos.listar(1L, inicio, fim)).thenReturn(List.of());
        assertTrue(service.listar(inicio, fim).isEmpty()); verify(compromissos).listar(1L, inicio, fim);
        erro(422, () -> service.listar(fim, inicio)); erro(422, () -> service.listar(null, fim));
    }
    @Test void membroLeMasNaoEscreveEAdminPodeEscrever() {
        autenticar("member", 1L); erro(403, () -> service.criar(request()));
        erro(403, () -> service.atualizar(1L, request())); erro(403, () -> service.excluir(1L));
        when(compromissos.listar(eq(1L), any(), any())).thenReturn(List.of());
        assertTrue(service.listar(request().getData(), request().getData()).isEmpty());
        autenticar("admin", 1L); assertNotNull(service.criar(request()));
    }
    @Test void atualizarEExcluirPreservamTenant() {
        var c = new Compromisso(); c.setId(8L); c.setEmpresa(empresa);
        when(compromissos.buscarPorIdEEmpresaId(8L, 1L)).thenReturn(Optional.of(c));
        var r = request(); r.setTitulo("Editado"); r.setData(LocalDate.of(2000, 1, 1));
        c.setData(r.getData());
        var result = service.atualizar(8L, r);
        assertEquals("Editado", result.titulo()); assertEquals(r.getData(), result.data());
        assertSame(empresa, c.getEmpresa()); service.excluir(8L); verify(compromissos).delete(c); verify(compromissos).flush();
    }
    @Test void sobreposicaoPermitidaEConsultaUsaTenantAtual() {
        assertNotNull(service.criar(request())); assertNotNull(service.criar(request()));
        autenticar("owner", 9L);
        when(compromissos.listar(9L, request().getData(), request().getData())).thenReturn(List.of());
        service.listar(request().getData(), request().getData());
        verify(compromissos).listar(9L, request().getData(), request().getData());
        when(compromissos.buscarPorIdEEmpresaId(10L, 9L)).thenReturn(Optional.empty());
        erro(404, () -> service.buscar(10L));
    }
    @Test void conflitoDeVinculoConcorrenteRetorna409() {
        doThrow(new org.springframework.dao.DataIntegrityViolationException("fk")).when(compromissos).saveAndFlush(any());
        erro(409, () -> service.criar(request()));
    }
    @Test void consultasJpqlCompilamSemConexaoBanco() throws Exception {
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
            for (var metodo : CompromissoRepository.class.getDeclaredMethods()) {
                var q = metodo.getAnnotation(org.springframework.data.jpa.repository.Query.class);
                if (q != null) assertDoesNotThrow(() -> sessao.createQuery(q.value()), metodo.getName());
            }
        }
    }
    void erro(int status, org.junit.jupiter.api.function.Executable acao) {
        assertEquals(status, assertThrows(ExcecaoApi.class, acao).getStatus().value());
    }
}

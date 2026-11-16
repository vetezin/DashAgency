package com.agencia.financeiro.servico;

import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.empresa.service.EmpresaService;
import com.agencia.financeiro.servico.dao.ServicoRepository;
import com.agencia.financeiro.servico.dto.ServicoRequest;
import com.agencia.financeiro.servico.model.Servico;
import com.agencia.financeiro.servico.service.ServicoService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ServicoServiceTest {
    private final ServicoRepository repository = mock(ServicoRepository.class);
    private final EmpresaService empresas = mock(EmpresaService.class);
    private final ServicoService service = new ServicoService(repository, empresas, new UsuarioAutenticadoService());
    private final ServicoRequest request = new ServicoRequest("Servico", "Descricao", new BigDecimal("12.50"), true);

    @BeforeEach void autenticar() { sessao("owner"); }
    @AfterEach void limpar() { SecurityContextHolder.clearContext(); }

    @Test void membroConsultaMasNaoEscreve() {
        sessao("member");
        when(repository.buscarPorIdEEmpresaId(7L, 10L)).thenReturn(Optional.of(entidade()));
        assertThat(service.buscar(7L).empresaId()).isEqualTo(10L);
        assertThatThrownBy(() -> service.criar(request)).isInstanceOfSatisfying(ExcecaoApi.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
        assertThatThrownBy(() -> service.atualizar(7L, request)).isInstanceOf(ExcecaoApi.class);
        assertThatThrownBy(() -> service.alterarStatus(7L, false)).isInstanceOf(ExcecaoApi.class);
        verify(repository, never()).saveAndFlush(any());
        verify(repository, never()).buscarParaAtualizacaoPorIdEEmpresaId(any(), any());
    }

    @ParameterizedTest @ValueSource(strings = {"owner", "admin"})
    void criaSomenteNaEmpresaAutenticada(String perfil) {
        sessao(perfil);
        Empresa empresa = entidade().getEmpresa();
        when(empresas.obterReferencia(10L)).thenReturn(empresa);
        when(repository.saveAndFlush(any())).thenAnswer(i -> { Servico s = i.getArgument(0); s.setId(8L); return s; });
        var resposta = service.criar(request);
        assertThat(resposta.empresaId()).isEqualTo(10L);
        assertThat(resposta.nome()).isEqualTo("Servico");
        assertThat(resposta.descricao()).isEqualTo("Descricao");
        assertThat(resposta.precoBase()).isEqualByComparingTo("12.50");
        assertThat(resposta.ativo()).isTrue();
        verify(empresas).obterReferencia(10L);
    }

    @Test void isolaLookupLeituraEEscrita() {
        assertThatThrownBy(() -> service.buscar(99L)).isInstanceOfSatisfying(ExcecaoApi.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
        assertThatThrownBy(() -> service.atualizar(99L, request)).hasMessage("Servico nao encontrado.");
        assertThatThrownBy(() -> service.alterarStatus(99L, false)).hasMessage("Servico nao encontrado.");
        verify(repository).buscarPorIdEEmpresaId(99L, 10L);
        verify(repository, times(2)).buscarParaAtualizacaoPorIdEEmpresaId(99L, 10L);
        verify(repository, never()).findById(any());
        verify(repository, never()).saveAndFlush(any());
    }

    @Test void atualizaCamposEStatusComLookupTenant() {
        Servico entidade = entidade();
        when(repository.buscarParaAtualizacaoPorIdEEmpresaId(7L, 10L)).thenReturn(Optional.of(entidade));
        when(repository.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));
        assertThat(service.atualizar(7L, request).precoBase()).isEqualByComparingTo("12.50");
        assertThat(service.alterarStatus(7L, false).ativo()).isFalse();
        assertThat(entidade.getEmpresa().getId()).isEqualTo(10L);
        verifyNoInteractions(empresas);
    }

    @ParameterizedTest @ValueSource(strings = {"todos", "all", "ativo", "active", "inativo", "inactive"})
    void filtraEPaginaNaEmpresaAtual(String status) {
        Boolean ativo = switch (status) { case "ativo", "active" -> true; case "inativo", "inactive" -> false; default -> null; };
        var pagina = PageRequest.of(1, 20);
        when(repository.pesquisar(10L, "%design%", ativo, pagina)).thenReturn(new PageImpl<>(List.of(entidade()), pagina, 21));
        var resposta = service.listar(" Design ", status, 2, 20);
        assertThat(resposta.pagina()).isEqualTo(2);
        assertThat(resposta.totalItens()).isEqualTo(21);
        assertThat(resposta.totalPaginas()).isEqualTo(2);
        assertThat(resposta.itens()).hasSize(1);
    }

    @Test void buscaVaziaSemFiltro() {
        when(repository.pesquisar(10L, null, null, PageRequest.of(0, 20))).thenReturn(Page.empty(PageRequest.of(0, 20)));
        assertThat(service.listar("  ", "todos", 1, 20).itens()).isEmpty();
    }

    @ParameterizedTest @ValueSource(strings = {"errado", "", "ATIVO", "false"})
    void rejeitaStatusDesconhecido(String status) {
        assertThatThrownBy(() -> service.listar(null, status, 1, 20)).isInstanceOfSatisfying(ExcecaoApi.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY));
        verifyNoInteractions(repository);
    }

    @Test void rejeitaPaginacaoInvalida() {
        assertThatThrownBy(() -> service.listar(null, "todos", 0, 20)).isInstanceOf(ExcecaoApi.class);
        assertThatThrownBy(() -> service.listar(null, "todos", 1, 101)).isInstanceOf(ExcecaoApi.class);
        assertThatThrownBy(() -> service.listar(null, "todos", 1, 0)).isInstanceOf(ExcecaoApi.class);
        verifyNoInteractions(repository);
    }

    @Test void exigeAutenticacao() {
        limpar();
        assertThatThrownBy(() -> service.buscar(7L)).isInstanceOfSatisfying(ExcecaoApi.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
        verifyNoInteractions(repository);
    }

    @Test void exigeEmpresaNaSessao() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new UsuarioAutenticado(1L, null, "owner"), null, List.of()));
        assertThatThrownBy(() -> service.buscar(7L)).isInstanceOf(ExcecaoApi.class);
        assertThatThrownBy(() -> service.listar(null, "todos", 1, 20)).isInstanceOf(ExcecaoApi.class);
        assertThatThrownBy(() -> service.criar(request)).isInstanceOf(ExcecaoApi.class);
        assertThatThrownBy(() -> service.atualizar(7L, request)).isInstanceOf(ExcecaoApi.class);
        assertThatThrownBy(() -> service.alterarStatus(7L, true)).isInstanceOf(ExcecaoApi.class);
        verifyNoInteractions(repository, empresas);
    }

    @Test void traduzConflitoDePersistencia() {
        when(empresas.obterReferencia(10L)).thenReturn(entidade().getEmpresa());
        when(repository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("constraint"));
        assertThatThrownBy(() -> service.criar(request)).isInstanceOfSatisfying(ExcecaoApi.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test void contratoHttpRejeitaEntradaInvalidaSemPersistir() throws Exception {
        var http = org.springframework.test.web.servlet.setup.MockMvcBuilders
                .standaloneSetup(new com.agencia.financeiro.servico.controller.ServicoController(service))
                .setControllerAdvice(new com.agencia.financeiro.compartilhado.exception.TratadorExcecoesApi()).build();
        http.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/servicos")
                .contentType("application/json").content("{\"nome\":\"x\",\"preco_base\":-1}"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isUnprocessableEntity())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.detalhe").isArray());
        http.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/api/servicos/7/status")
                .contentType("application/json").content("{}"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isUnprocessableEntity());
        http.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/servicos?status=errado"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isUnprocessableEntity());
        verifyNoInteractions(repository);
    }

    @Test void contratoHttpCriaConsultaAtualizaEAlteraStatus() throws Exception {
        var http = org.springframework.test.web.servlet.setup.MockMvcBuilders
                .standaloneSetup(new com.agencia.financeiro.servico.controller.ServicoController(service))
                .setControllerAdvice(new com.agencia.financeiro.compartilhado.exception.TratadorExcecoesApi()).build();
        when(empresas.obterReferencia(10L)).thenReturn(entidade().getEmpresa());
        when(repository.saveAndFlush(any())).thenAnswer(i -> { Servico s = i.getArgument(0); s.setId(7L); return s; });
        when(repository.buscarPorIdEEmpresaId(7L, 10L)).thenReturn(Optional.of(entidade()));
        when(repository.buscarParaAtualizacaoPorIdEEmpresaId(7L, 10L)).thenReturn(Optional.of(entidade()));
        when(repository.pesquisar(10L, null, null, PageRequest.of(0, 20)))
                .thenReturn(new PageImpl<>(List.of(entidade()), PageRequest.of(0, 20), 1));
        http.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/servicos")
                .contentType("application/json").content("{\"nome\":\"Servico\",\"preco_base\":0,\"empresa_id\":999}"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isCreated())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.empresa_id").value(10))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.preco_base").value(0))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.ativo").value(true));
        http.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/servicos/7"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk());
        http.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/servicos"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.page").value(1))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.total_itens").value(1));
        http.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/servicos/7")
                .contentType("application/json").content("{\"nome\":\"Editado\",\"preco_base\":12.50}"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.nome").value("Editado"));
        http.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/api/servicos/7/status")
                .contentType("application/json").content("{\"ativo\":false}"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.ativo").value(false));
    }

    private Servico entidade() {
        Empresa empresa = new Empresa(); empresa.setId(10L);
        Servico servico = new Servico(); servico.setId(7L); servico.setEmpresa(empresa);
        servico.setNome("Anterior"); servico.setPrecoBase(BigDecimal.ZERO); return servico;
    }
    private void sessao(String perfil) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(new UsuarioAutenticado(1L, 10L, perfil), null, List.of()));
    }
}

package com.agencia.financeiro.compartilhado.service;

import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.categoria.model.Categoria;
import com.agencia.financeiro.categoria.service.CategoriaService;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.empresa.service.EmpresaService;
import com.agencia.financeiro.cliente.model.Cliente;
import com.agencia.financeiro.orcamento.dao.OrcamentoRepository;
import com.agencia.financeiro.orcamento.model.Orcamento;
import com.agencia.financeiro.orcamento.service.OrcamentoService;
import com.agencia.financeiro.projeto.model.Projeto;
import com.agencia.financeiro.projeto.service.ProjetoService;
import com.agencia.financeiro.receita.dao.ReceitaRepository;
import com.agencia.financeiro.receita.dto.*;
import com.agencia.financeiro.receita.enums.StatusReceita;
import com.agencia.financeiro.receita.model.Receita;
import com.agencia.financeiro.receita.service.ReceitaService;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class VinculoOrcamentoTest {
    private final ReceitaRepository receitas = mock(ReceitaRepository.class);
    private final OrcamentoRepository orcamentos = mock(OrcamentoRepository.class);
    private final ProjetoService projetos = mock(ProjetoService.class);
    private final CategoriaService categorias = mock(CategoriaService.class);
    private final UsuarioAutenticadoService usuario = mock(UsuarioAutenticadoService.class);
    private final ReceitaService service = new ReceitaService(receitas, projetos, categorias, usuario, orcamentos);
    private final OrcamentoService orcamentoService = new OrcamentoService(orcamentos, mock(EmpresaService.class), usuario, receitas);
    private Orcamento orcamento;
    private Projeto projeto;
    private Categoria categoria;

    @BeforeEach void preparar() {
        var autenticado = new UsuarioAutenticado(1L, 11L, "editor");
        when(usuario.exigirEditor()).thenReturn(autenticado);
        when(usuario.exigirEditor(anyString())).thenReturn(autenticado);
        var empresa = new Empresa(); empresa.setId(11L);
        var cliente = new Cliente(); cliente.setId(20L); cliente.setNome("Cliente");
        projeto = new Projeto(); projeto.setId(30L); projeto.setEmpresa(empresa); projeto.setCliente(cliente);
        categoria = new Categoria(); categoria.setId(40L);
        when(projetos.validarVinculoFinanceiro(30L, 11L)).thenReturn(projeto);
        when(categorias.validarParaLancamento(eq(40L), eq(11L), any())).thenReturn(categoria);
        when(receitas.saveAllAndFlush(anyList())).thenAnswer(i -> i.getArgument(0));
        when(receitas.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));
        orcamento = new Orcamento(); orcamento.setId(50L); orcamento.setEmpresa(empresa);
        when(orcamentos.buscarPorIdEEmpresaId(50L, 11L)).thenReturn(Optional.of(orcamento));
        when(orcamentos.buscarParaAtualizacaoPorIdEEmpresaId(50L, 11L)).thenReturn(Optional.of(orcamento));
    }

    private CadastroReceitaRequest cadastro(Long id) throws Exception {
        var request = JsonMapper.builder().build().readValue("{\"orcamento_id\":" + id + "}", CadastroReceitaRequest.class);
        request.setProjetoId(30L); request.setCategoriaId(40L);
        request.setValorTotal(new BigDecimal("100.00")); request.setQuantidadeParcelas(3);
        request.setDataVencimento(LocalDate.of(2026, 11, 11)); request.setDescricao("Receita");
        return request;
    }

    @Test void todasParcelasRecebemVinculoEResposta() throws Exception {
        var respostas = service.criar(cadastro(50L));
        assertThat(respostas).hasSize(3);
        for (var resposta : respostas) {
            assertThat(JsonMapper.builder().findAndAddModules().build().valueToTree(resposta).get("orcamento_id").asLong()).isEqualTo(50L);
        }
        verify(receitas).saveAllAndFlush(argThat(parcelas -> java.util.stream.StreamSupport.stream(parcelas.spliterator(), false).allMatch(p -> p.getOrcamento() == orcamento)));
    }

    @ParameterizedTest @ValueSource(longs = {0L, -1L})
    void criacaoExigeIdPositivo(Long id) throws Exception {
        try (var factory = jakarta.validation.Validation.buildDefaultValidatorFactory()) {
            assertThat(factory.getValidator().validate(cadastro(id)))
                    .anySatisfy(erro -> assertThat(erro.getPropertyPath().toString()).isEqualTo("orcamentoId"));
        }
    }

    @Test void idOmitidoPermaneceOpcional() throws Exception {
        assertThat(JsonMapper.builder().build().readValue("{}", CadastroReceitaRequest.class).getOrcamentoId()).isNull();
    }

    @Test void semIdMantemVinculoNulo() throws Exception {
        var request = cadastro(null);
        var respostas = service.criar(request);
        assertThat(respostas).allSatisfy(resposta -> assertThat(resposta.orcamentoId()).isNull());
        verify(receitas).saveAllAndFlush(argThat(parcelas -> java.util.stream.StreamSupport.stream(parcelas.spliterator(), false).allMatch(p -> p.getOrcamento() == null)));
        verify(orcamentos, never()).buscarPorIdEEmpresaId(any(), any());
    }

    @ParameterizedTest @ValueSource(longs = {99L, 100L})
    void inexistenteOuTerceiroRetorna422SemGravar(Long id) throws Exception {
        var request = cadastro(id);
        assertThatThrownBy(() -> service.criar(request)).isInstanceOfSatisfying(ExcecaoApi.class,
                e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY));
        verify(orcamentos).buscarPorIdEEmpresaId(id, 11L);
        verifyNoInteractions(receitas);
    }

    @Test void edicaoPreservaVinculo() {
        var receita = new Receita(); receita.setEmpresa(projeto.getEmpresa()); receita.setOrcamento(orcamento);
        when(receitas.buscarPorIdEEmpresaId(60L, 11L)).thenReturn(Optional.of(receita));
        service.atualizar(60L, new AtualizacaoReceitaRequest(30L, 40L, BigDecimal.ONE, LocalDate.now(), StatusReceita.PENDENTE, "Editada"));
        assertThat(receita.getOrcamento()).isSameAs(orcamento);
    }

    @ParameterizedTest @ValueSource(strings = {"50", "99", "null"})
    void edicaoRejeitaQualquerTentativaDeVinculo(String valor) {
        var mapper = JsonMapper.builder().disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build();
        assertThatThrownBy(() -> mapper.readValue("{\"orcamento_id\":" + valor + "}", AtualizacaoReceitaRequest.class))
                .hasRootCauseInstanceOf(IllegalArgumentException.class);
    }

    @Test void exclusaoVinculadaRetorna409SemExcluir() throws Exception {
        when(receitas.existsByOrcamentoIdAndEmpresaId(50L, 11L)).thenReturn(true);
        assertConflito(() -> orcamentoService.excluir(50L));
        verify(orcamentos, never()).delete(any());
    }

    @Test void exclusaoLivreExcluiEFlush() {
        orcamentoService.excluir(50L);
        verify(orcamentos).delete(orcamento); verify(orcamentos).flush();
    }

    @Test void concorrenciaDeVinculoRetorna409() {
        doThrow(new DataIntegrityViolationException("FK")).when(orcamentos).flush();
        assertConflito(() -> orcamentoService.excluir(50L));
    }

    private void assertConflito(Runnable acao) {
        assertThatThrownBy(acao::run).isInstanceOfSatisfying(ExcecaoApi.class, e -> {
            assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT);
            assertThat(e.getMessage()).contains("receitas", "parcelas").doesNotContain("faturas");
        });
    }
}

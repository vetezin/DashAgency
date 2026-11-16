package com.agencia.financeiro.orcamento;

import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.empresa.service.EmpresaService;
import com.agencia.financeiro.orcamento.dao.OrcamentoRepository;
import com.agencia.financeiro.orcamento.dto.OrcamentoRequest;
import com.agencia.financeiro.orcamento.enums.OrcamentoStatus;
import com.agencia.financeiro.orcamento.model.Orcamento;
import com.agencia.financeiro.orcamento.service.OrcamentoService;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class OrcamentoServiceTest {
    private final OrcamentoRepository repository = mock(OrcamentoRepository.class);
    private final EmpresaService empresas = mock(EmpresaService.class);
    private final UsuarioAutenticadoService usuario = mock(UsuarioAutenticadoService.class);
    private final com.agencia.financeiro.servico.dao.ServicoRepository catalogo = mock(com.agencia.financeiro.servico.dao.ServicoRepository.class);
    private final com.agencia.financeiro.cliente.service.ClienteService clientes = mock(com.agencia.financeiro.cliente.service.ClienteService.class);
    private final OrcamentoService service = new OrcamentoService(repository, empresas, usuario,
            mock(com.agencia.financeiro.receita.dao.ReceitaRepository.class), catalogo, clientes, mock(com.agencia.financeiro.projeto.dao.ProjetoRepository.class));

    private Orcamento entidade;

    @BeforeEach void preparar() {
        var autenticado = new UsuarioAutenticado(1L, 7L, "editor");
        when(usuario.exigirEditor(anyString())).thenReturn(autenticado);
        when(usuario.exigirUsuarioAtual()).thenReturn(autenticado);
        var empresa = new Empresa();
        empresa.setId(7L);
        when(empresas.obterReferencia(7L)).thenReturn(empresa);
        entidade = new Orcamento();
        entidade.setId(10L);
        entidade.setEmpresa(empresa);
        var cliente = new com.agencia.financeiro.cliente.model.Cliente(); cliente.setId(3L); cliente.setEmpresa(empresa); entidade.setCliente(cliente);
        when(clientes.validarVinculo(3L,7L)).thenReturn(cliente);
        entidade.setDescricao("Proposta");
        entidade.setValorSugerido(BigDecimal.ONE);
        when(repository.buscarParaAtualizacaoPorIdEEmpresaId(10L, 7L)).thenReturn(Optional.of(entidade));
        when(repository.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @ParameterizedTest
    @CsvSource({"PENDENTE,PENDENTE", "PENDENTE,APROVADO", "PENDENTE,REPROVADO", "REPROVADO,PENDENTE", "REPROVADO,REPROVADO"})
    void aceitaTransicoesPutEPatch(OrcamentoStatus atual, OrcamentoStatus destino) {
        entidade.setStatus(atual);
        assertThat(service.alterarStatus(10L, destino).status()).isEqualTo(destino.getValorExterno());
        entidade.setStatus(atual);
        assertThat(service.atualizar(10L, request(destino)).status())
                .isEqualTo(destino.getValorExterno());
    }

    @ParameterizedTest
    @CsvSource({"APROVADO,PENDENTE", "APROVADO,APROVADO", "APROVADO,REPROVADO"})
    void rejeitaTransicoesPutEPatch(OrcamentoStatus atual, OrcamentoStatus destino) {
        entidade.setStatus(atual);
        assertStatus(() -> service.alterarStatus(10L, destino), HttpStatus.CONFLICT);
        assertStatus(() -> service.atualizar(10L, request(destino)), HttpStatus.CONFLICT);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test void statusOmitidoPreservaAtualNaEdicao() throws Exception {
        entidade.setStatus(OrcamentoStatus.REPROVADO);
        var request = JsonMapper.builder().build().readValue("{\"cliente_id\":3,\"descricao\":\"Proposta\",\"valor_final\":1}", OrcamentoRequest.class);
        assertThat(service.atualizar(10L, request).status()).isEqualTo("reprovado");
    }

    @Test void criacaoUsaEmpresaJwtERascunho() throws Exception {
        var servico = new com.agencia.financeiro.servico.model.Servico(); servico.setId(2L);
        when(catalogo.buscarParaAtualizacaoPorIdEEmpresaId(2L, 7L)).thenReturn(Optional.of(servico));
        var request = JsonMapper.builder().build().readValue("{\"cliente_id\":3,\"descricao\":\"Proposta\",\"servicos\":[{\"servico_id\":2,\"descricao\":\"Contrato\",\"quantidade\":1,\"valor_unitario\":1}]}", OrcamentoRequest.class);
        var response = service.criar(request);
        assertThat(response.empresaId()).isEqualTo(7L);
        assertThat(response.status()).isEqualTo("pendente");
    }

    @Test void escritaExigeEditorAntesDeAcessarDados() {
        when(usuario.exigirEditor(anyString())).thenThrow(new ExcecaoApi(HttpStatus.FORBIDDEN, "Sem permissao"));
        assertStatus(() -> service.criar(new OrcamentoRequest()), HttpStatus.FORBIDDEN);
        assertStatus(() -> service.atualizar(10L, new OrcamentoRequest()), HttpStatus.FORBIDDEN);
        assertStatus(() -> service.alterarStatus(10L, OrcamentoStatus.APROVADO), HttpStatus.FORBIDDEN);
        assertStatus(() -> service.excluir(10L), HttpStatus.FORBIDDEN);
        verifyNoInteractions(repository, empresas);
    }

    @Test void idDeTerceiroRetorna404EmTodasOperacoes() {
        assertStatus(() -> service.buscar(99L), HttpStatus.NOT_FOUND);
        assertStatus(() -> service.atualizar(99L, new OrcamentoRequest()), HttpStatus.NOT_FOUND);
        assertStatus(() -> service.alterarStatus(99L, OrcamentoStatus.APROVADO), HttpStatus.NOT_FOUND);
        assertStatus(() -> service.excluir(99L), HttpStatus.NOT_FOUND);
        verify(repository).buscarPorIdEEmpresaId(99L, 7L);
        verify(repository, times(3)).buscarParaAtualizacaoPorIdEEmpresaId(99L, 7L);
    }

    @Test void filtraPeriodoInclusivoEEmpresaJwt() {
        var inicio = java.time.LocalDate.of(2026, 11, 1);
        var fim = java.time.LocalDate.of(2026, 11, 30);
        entidade.setDataEmissao(inicio);
        when(repository.pesquisar(7L, "%proposta%", OrcamentoStatus.APROVADO, inicio, fim)).thenReturn(java.util.List.of(entidade));
        var respostas = service.listar(" Proposta ", "aprovado", inicio, fim, 7L);
        assertThat(respostas).hasSize(1);
        assertThat(respostas.getFirst().dataEmissao()).isEqualTo(inicio);
        verify(repository).pesquisar(7L, "%proposta%", OrcamentoStatus.APROVADO, inicio, fim);
    }

    @Test void rejeitaPeriodoInvertidoEEmpresaDivergente() {
        var hoje = java.time.LocalDate.of(2026, 11, 11);
        assertStatus(() -> service.listar(null, "all", hoje, hoje.minusDays(1), null), HttpStatus.UNPROCESSABLE_ENTITY);
        assertStatus(() -> service.listar(null, "all", null, null, 8L), HttpStatus.UNPROCESSABLE_ENTITY);
        verifyNoInteractions(repository);
    }

    @Test void validaEmpresaEnviadaEPreservaEmpresaNaEdicao() throws Exception {
        var mapper = JsonMapper.builder().build();
        var divergente = mapper.readValue("{\"cliente_id\":3,\"descricao\":\"Proposta\",\"valor_final\":1,\"empresa_id\":8}", OrcamentoRequest.class);
        assertStatus(() -> service.criar(divergente), HttpStatus.UNPROCESSABLE_ENTITY);
        assertStatus(() -> service.atualizar(10L, divergente), HttpStatus.UNPROCESSABLE_ENTITY);
        var empresaOriginal = entidade.getEmpresa();
        var igual = mapper.readValue("{\"cliente_id\":3,\"descricao\":\"Proposta\",\"valor_final\":1,\"empresa_id\":7}", OrcamentoRequest.class);
        assertThat(service.atualizar(10L, igual).empresaId()).isEqualTo(7L);
        assertThat(entidade.getEmpresa()).isSameAs(empresaOriginal);
        var nulo = mapper.readValue("{\"cliente_id\":3,\"descricao\":\"Proposta\",\"valor_final\":1,\"empresa_id\":null}", OrcamentoRequest.class);
        assertStatus(() -> service.criar(nulo), HttpStatus.UNPROCESSABLE_ENTITY);
        assertStatus(() -> service.atualizar(10L, nulo), HttpStatus.UNPROCESSABLE_ENTITY);
    }

    @Test void naoAutenticadoNaoAcessaDados() {
        when(usuario.exigirUsuarioAtual()).thenThrow(new ExcecaoApi(HttpStatus.UNAUTHORIZED, "Sem autenticacao"));
        when(usuario.exigirEditor(anyString())).thenThrow(new ExcecaoApi(HttpStatus.UNAUTHORIZED, "Sem autenticacao"));
        assertStatus(() -> service.listar(null, "all", null, null, null), HttpStatus.UNAUTHORIZED);
        assertStatus(() -> service.buscar(10L), HttpStatus.UNAUTHORIZED);
        assertStatus(() -> service.criar(new OrcamentoRequest()), HttpStatus.UNAUTHORIZED);
        assertStatus(() -> service.atualizar(10L, new OrcamentoRequest()), HttpStatus.UNAUTHORIZED);
        assertStatus(() -> service.alterarStatus(10L, OrcamentoStatus.APROVADO), HttpStatus.UNAUTHORIZED);
        assertStatus(() -> service.excluir(10L), HttpStatus.UNAUTHORIZED);
        verifyNoInteractions(repository, empresas);
    }

    private OrcamentoRequest request(OrcamentoStatus status) {
        var r = new OrcamentoRequest("Proposta", BigDecimal.ONE, status); r.setClienteId(3L); return r;
    }

    private void assertStatus(Runnable acao, HttpStatus status) {
        assertThatThrownBy(acao::run).isInstanceOfSatisfying(ExcecaoApi.class,
                exception -> assertThat(exception.getStatus()).isEqualTo(status));
    }
}

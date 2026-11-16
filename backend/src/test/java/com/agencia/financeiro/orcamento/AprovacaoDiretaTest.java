package com.agencia.financeiro.orcamento;

import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.cliente.model.Cliente;
import com.agencia.financeiro.cliente.service.ClienteService;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.empresa.service.EmpresaService;
import com.agencia.financeiro.orcamento.controller.OrcamentoController;
import com.agencia.financeiro.orcamento.dao.OrcamentoRepository;
import com.agencia.financeiro.orcamento.enums.OrcamentoStatus;
import com.agencia.financeiro.orcamento.model.Orcamento;
import com.agencia.financeiro.orcamento.model.OrcamentoServico;
import com.agencia.financeiro.orcamento.service.OrcamentoService;
import com.agencia.financeiro.projeto.dao.ProjetoRepository;
import com.agencia.financeiro.projeto.enums.StatusProjeto;
import com.agencia.financeiro.projeto.model.Projeto;
import com.agencia.financeiro.receita.dao.ReceitaRepository;
import com.agencia.financeiro.servico.dao.ServicoRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.http.ResponseEntity;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AprovacaoDiretaTest {
    final OrcamentoRepository orcamentos = mock(OrcamentoRepository.class);
    final ProjetoRepository projetos = mock(ProjetoRepository.class);
    final ReceitaRepository receitas = mock(ReceitaRepository.class);
    final ServicoRepository catalogo = mock(ServicoRepository.class);
    final ClienteService clientes = mock(ClienteService.class);
    final UsuarioAutenticadoService usuario = mock(UsuarioAutenticadoService.class);
    final OrcamentoService service = new OrcamentoService(orcamentos, mock(EmpresaService.class),
            usuario, receitas, catalogo, clientes, projetos);
    final Orcamento origem = new Orcamento();
    MockMvc http;

    @RestControllerAdvice
    static class Erros {
        @ExceptionHandler(ExcecaoApi.class)
        ResponseEntity<Void> tratar(ExcecaoApi erro) {
            return ResponseEntity.status(erro.getStatus()).build();
        }
    }

    MockMvc montarHttp(OrcamentoService alvo) {
        return MockMvcBuilders.standaloneSetup(new OrcamentoController(alvo))
                .setControllerAdvice(new Erros()).build();
    }

    @BeforeEach void preparar() {
        var empresa = new Empresa(); empresa.setId(7L);
        var cliente = new Cliente(); cliente.setId(3L); cliente.setEmpresa(empresa);
        origem.setId(10L); origem.setEmpresa(empresa); origem.setCliente(cliente);
        origem.setStatus(OrcamentoStatus.PENDENTE);
        origem.setValorSugerido(BigDecimal.TEN); origem.setValorFinal(BigDecimal.TEN);
        var item = new OrcamentoServico(); item.setDescricao("Snapshot");
        item.setQuantidade(BigDecimal.ONE); item.setValorUnitario(BigDecimal.TEN);
        origem.getServicos().add(item);
        when(usuario.exigirEditor(anyString())).thenReturn(new UsuarioAutenticado(1L, 7L, "admin"));
        when(usuario.exigirUsuarioAtual()).thenReturn(new UsuarioAutenticado(1L, 7L, "member"));
        when(orcamentos.buscarParaAtualizacaoPorIdEEmpresaId(10L, 7L)).thenReturn(Optional.of(origem));
        when(clientes.validarVinculo(3L, 7L)).thenReturn(cliente);
        when(projetos.saveAndFlush(any())).thenAnswer(i -> {
            Projeto projeto = i.getArgument(0); projeto.setId(20L); return projeto;
        });
        http = montarHttp(service);
    }

    String pedido(String valor) {
        return "{\"nome\":\" Projeto \",\"descricao\":\" Descricao \",\"valor_final\":" + valor + "}";
    }

    @Test void aprovaPendenteComValorNegociadoECopiaIndependente() throws Exception {
        http.perform(post("/api/orcamentos/10/aprovar").contentType("application/json").content(pedido("8.50")))
                .andExpect(status().isCreated()).andExpect(jsonPath("id").value(20));
        assertThat(origem.getStatus()).isEqualTo(OrcamentoStatus.APROVADO);
        assertThat(origem.getValorFinal()).isEqualByComparingTo("8.50");
        assertThat(origem.getValorSugerido()).isEqualByComparingTo("10");
        var projeto = origem.getProjeto();
        assertThat(projeto.getNome()).isEqualTo("Projeto");
        assertThat(projeto.getDescricao()).isEqualTo("Descricao");
        assertThat(projeto.getStatus()).isEqualTo(StatusProjeto.ATIVO);
        assertThat(projeto.getCliente()).isSameAs(origem.getCliente());
        assertThat(projeto.getReceitaPrevista()).isEqualByComparingTo("8.50");
        var copia = projeto.getServicos().getFirst();
        origem.getServicos().getFirst().setDescricao("Alterado");
        origem.getServicos().getFirst().setValorUnitario(BigDecimal.ONE);
        assertThat(copia.getDescricao()).isEqualTo("Snapshot");
        assertThat(copia.getSubtotal()).isEqualByComparingTo("10");
        verify(usuario).exigirEditor(anyString());
        verify(orcamentos).buscarParaAtualizacaoPorIdEEmpresaId(10L, 7L);
        verifyNoInteractions(receitas, catalogo);
        http.perform(post("/api/orcamentos/10/aprovar").contentType("application/json").content(pedido("9")))
                .andExpect(status().isConflict());
        assertThat(origem.getValorFinal()).isEqualByComparingTo("8.50");
    }

    @ParameterizedTest @ValueSource(strings = {"0", "-1", "0.001", "10000000000", "null"})
    void rejeitaValorInvalidoSemMutacao(String valor) throws Exception {
        http.perform(post("/api/orcamentos/10/aprovar").contentType("application/json").content(pedido(valor)))
                .andExpect(status().isBadRequest());
        assertThat(origem.getStatus()).isEqualTo(OrcamentoStatus.PENDENTE);
        assertThat(origem.getValorFinal()).isEqualByComparingTo("10");
        verify(projetos, never()).saveAndFlush(any());
    }

    @Test void aceitaLimitesMonetarioENome() throws Exception {
        var body = pedido("9999999999.99").replace(" Projeto ", "N".repeat(120));
        http.perform(post("/api/orcamentos/10/aprovar").contentType("application/json").content(body))
                .andExpect(status().isCreated());
    }

    @Test void rejeitaNomeAcimaDoLimite() throws Exception {
        http.perform(post("/api/orcamentos/10/aprovar").contentType("application/json")
                .content(pedido("8.50").replace(" Projeto ", "N".repeat(121))))
                .andExpect(status().isBadRequest());
        verify(projetos, never()).saveAndFlush(any());
    }

    @Test void membroNaoAprova() throws Exception {
        when(usuario.exigirEditor(anyString())).thenThrow(new ExcecaoApi(HttpStatus.FORBIDDEN, "Sem permissao"));
        http.perform(post("/api/orcamentos/10/aprovar").contentType("application/json").content(pedido("8.50")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(orcamentos, projetos, clientes);
    }

    @Test void outraEmpresaNaoEncontraOrigem() throws Exception {
        http.perform(post("/api/orcamentos/99/aprovar").contentType("application/json").content(pedido("8.50")))
                .andExpect(status().isNotFound());
        verify(orcamentos).buscarParaAtualizacaoPorIdEEmpresaId(99L, 7L);
        verifyNoInteractions(projetos, clientes);
    }

    @Test void naoRenegociaAprovadoHistorico() throws Exception {
        origem.setStatus(OrcamentoStatus.APROVADO);
        http.perform(post("/api/orcamentos/10/aprovar").contentType("application/json").content(pedido("8.50")))
                .andExpect(status().isConflict());
        assertThat(origem.getValorFinal()).isEqualByComparingTo("10");
        verify(projetos, never()).saveAndFlush(any());
    }

    @Test void reprovadoNaoAprovaDiretamente() throws Exception {
        origem.setStatus(OrcamentoStatus.REPROVADO);
        http.perform(post("/api/orcamentos/10/aprovar").contentType("application/json").content(pedido("8.50")))
                .andExpect(status().isConflict());
    }

    @Test void origemJaVinculadaNaoGeraOutroMesmoCancelado() throws Exception {
        var existente = new Projeto(); existente.setStatus(StatusProjeto.CANCELADO);
        origem.setProjeto(existente);
        http.perform(post("/api/orcamentos/10/aprovar").contentType("application/json").content(pedido("8.50")))
                .andExpect(status().isConflict());
        origem.setProjeto(null);
        when(projetos.existsByOrcamentoIdAndEmpresaId(10L, 7L)).thenReturn(true);
        http.perform(post("/api/orcamentos/10/aprovar").contentType("application/json").content(pedido("8.50")))
                .andExpect(status().isConflict());
        assertThat(origem.getStatus()).isEqualTo(OrcamentoStatus.PENDENTE);
        verify(projetos, never()).saveAndFlush(any());
    }

    @Test void clienteInvalidoNaoAprova() throws Exception {
        when(clientes.validarVinculo(3L, 7L)).thenThrow(new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, "Cliente invalido"));
        http.perform(post("/api/orcamentos/10/aprovar").contentType("application/json").content(pedido("8.50")))
                .andExpect(status().isUnprocessableEntity());
        verify(projetos, never()).saveAndFlush(any());
    }

    @Test void falhaPersistindoSnapshotAcionaRollbackDaTransacaoSpring() throws Exception {
        var manager = mock(PlatformTransactionManager.class);
        var transaction = new SimpleTransactionStatus();
        when(manager.getTransaction(any())).thenReturn(transaction);
        var factory = new ProxyFactory(service);
        factory.addAdvice(new TransactionInterceptor(manager, new AnnotationTransactionAttributeSource()));
        http = montarHttp((OrcamentoService) factory.getProxy());
        doThrow(new org.springframework.dao.DataIntegrityViolationException("snapshot")).when(projetos).saveAndFlush(any());
        http.perform(post("/api/orcamentos/10/aprovar").contentType("application/json").content(pedido("8.50")))
                .andExpect(status().isConflict());
        verify(manager).rollback(transaction);
        verify(manager, never()).commit(any());
        assertThat(origem.getProjeto()).isNull();
        assertThat(origem.getStatus()).isEqualTo(OrcamentoStatus.PENDENTE);
        assertThat(origem.getValorFinal()).isEqualByComparingTo("10");
        verifyNoInteractions(receitas);
    }
}

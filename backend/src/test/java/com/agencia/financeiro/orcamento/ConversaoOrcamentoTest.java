package com.agencia.financeiro.orcamento;

import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.cliente.model.Cliente;
import com.agencia.financeiro.cliente.service.ClienteService;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.empresa.service.EmpresaService;
import com.agencia.financeiro.orcamento.dao.OrcamentoRepository;
import com.agencia.financeiro.orcamento.dto.OrcamentoRequest;
import com.agencia.financeiro.orcamento.enums.OrcamentoStatus;
import com.agencia.financeiro.orcamento.model.*;
import com.agencia.financeiro.orcamento.service.OrcamentoService;
import com.agencia.financeiro.projeto.dao.ProjetoRepository;
import com.agencia.financeiro.projeto.dto.ConversaoOrcamentoRequest;
import com.agencia.financeiro.projeto.enums.StatusProjeto;
import com.agencia.financeiro.projeto.model.Projeto;
import com.agencia.financeiro.receita.dao.ReceitaRepository;
import com.agencia.financeiro.servico.dao.ServicoRepository;
import com.agencia.financeiro.servico.model.Servico;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ConversaoOrcamentoTest {
    final OrcamentoRepository orcamentos = mock(OrcamentoRepository.class);
    final ProjetoRepository projetos = mock(ProjetoRepository.class);
    final ReceitaRepository receitas = mock(ReceitaRepository.class);
    final ClienteService clientes = mock(ClienteService.class);
    final UsuarioAutenticadoService usuario = mock(UsuarioAutenticadoService.class);
    final ServicoRepository catalogo = mock(ServicoRepository.class);
    final OrcamentoService service = new OrcamentoService(orcamentos,mock(EmpresaService.class),usuario,receitas,catalogo,clientes,projetos);
    final Orcamento origem = new Orcamento();
    @BeforeEach void preparar() {
        var empresa = new Empresa(); empresa.setId(7L);
        var cliente = new Cliente(); cliente.setId(3L); cliente.setEmpresa(empresa);
        origem.setId(10L); origem.setEmpresa(empresa); origem.setCliente(cliente);
        origem.setStatus(OrcamentoStatus.APROVADO); origem.setValorSugerido(BigDecimal.TEN); origem.setValorFinal(new BigDecimal("8.50"));
        var item = new OrcamentoServico(); item.setDescricao("Snapshot"); item.setQuantidade(BigDecimal.ONE);
        item.setValorUnitario(BigDecimal.TEN); item.setServico(new Servico()); origem.getServicos().add(item);
        when(usuario.exigirUsuarioAtual()).thenReturn(new UsuarioAutenticado(1L,7L,"member"));
        when(usuario.exigirEditor(anyString())).thenReturn(new UsuarioAutenticado(1L,7L,"admin"));
        when(orcamentos.buscarParaAtualizacaoPorIdEEmpresaId(10L,7L)).thenReturn(Optional.of(origem));
        when(clientes.validarVinculo(3L,7L)).thenReturn(cliente);
        when(projetos.saveAndFlush(any())).thenAnswer(i -> { Projeto p=i.getArgument(0); p.setId(20L); return p; });
    }
    @Test void membroConverteSnapshotSemCriarReceitaENaoRepete() {
        var resposta = service.converter(10L,new ConversaoOrcamentoRequest(" Projeto "," Descricao "));
        assertThat(resposta.status()).isEqualTo(StatusProjeto.ATIVO);
        assertThat(resposta.orcamentoId()).isEqualTo(10L);
        assertThat(resposta.clienteId()).isEqualTo(3L);
        assertThat(resposta.receitaPrevista()).isEqualByComparingTo("8.50");
        var captor = ArgumentCaptor.forClass(Projeto.class); verify(projetos).saveAndFlush(captor.capture());
        var copia = captor.getValue().getServicos().getFirst();
        assertThat(copia.getDescricao()).isEqualTo("Snapshot"); assertThat(copia.getSubtotal()).isEqualByComparingTo("10");
        origem.getServicos().getFirst().setDescricao("Mudanca"); assertThat(copia.getDescricao()).isEqualTo("Snapshot");
        assertThatThrownBy(() -> service.converter(10L,new ConversaoOrcamentoRequest("Outro",null))).isInstanceOf(ExcecaoApi.class);
        verifyNoInteractions(receitas,catalogo); verify(usuario,never()).exigirEditor(anyString());
    }
    @Test void pendenteOuDuplicadoNaoConverte() {
        origem.setStatus(OrcamentoStatus.PENDENTE);
        assertThatThrownBy(() -> service.converter(10L,new ConversaoOrcamentoRequest("Projeto",null))).isInstanceOf(ExcecaoApi.class);
        origem.setStatus(OrcamentoStatus.APROVADO); when(projetos.existsByOrcamentoIdAndEmpresaId(10L,7L)).thenReturn(true);
        assertThatThrownBy(() -> service.converter(10L,new ConversaoOrcamentoRequest("Projeto",null))).isInstanceOf(ExcecaoApi.class);
        verify(projetos,never()).saveAndFlush(any());
    }
    @Test void aprovadoNaoEditaNaoAlteraStatusNemExclui() {
        assertThatThrownBy(() -> service.atualizar(10L,new OrcamentoRequest())).isInstanceOf(ExcecaoApi.class);
        assertThatThrownBy(() -> service.alterarStatus(10L,OrcamentoStatus.APROVADO)).isInstanceOf(ExcecaoApi.class);
        assertThatThrownBy(() -> service.excluir(10L)).isInstanceOf(ExcecaoApi.class);
        verifyNoInteractions(receitas,catalogo); verify(orcamentos,never()).saveAndFlush(any());
    }
    @Test void tenantErradoRetornaNaoEncontrado() {
        assertThatThrownBy(() -> service.converter(99L,new ConversaoOrcamentoRequest("Projeto",null))).isInstanceOf(ExcecaoApi.class);
        verifyNoInteractions(clientes,projetos,receitas);
    }
    @Test void falhaNoSnapshotPropagaConflito() throws Exception {
        doThrow(new org.springframework.dao.DataIntegrityViolationException("snapshot")).when(projetos).saveAndFlush(any());
        assertThatThrownBy(() -> service.converter(10L,new ConversaoOrcamentoRequest("Projeto",null))).isInstanceOf(ExcecaoApi.class);
        assertThat(origem.getProjeto()).isNull();
        assertThat(OrcamentoService.class.getMethod("converter",Long.class,ConversaoOrcamentoRequest.class)
                .isAnnotationPresent(org.springframework.transaction.annotation.Transactional.class)).isTrue();
    }
}

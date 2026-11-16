package com.agencia.financeiro.orcamento;

import com.agencia.financeiro.orcamento.dto.*;
import com.agencia.financeiro.orcamento.model.*;
import com.agencia.financeiro.orcamento.dao.OrcamentoRepository;
import com.agencia.financeiro.orcamento.service.OrcamentoService;
import com.agencia.financeiro.servico.dao.ServicoRepository;
import com.agencia.financeiro.servico.model.Servico;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.empresa.service.EmpresaService;
import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.receita.dao.ReceitaRepository;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrcamentoServicoTest {
    final OrcamentoRepository repository = mock(OrcamentoRepository.class);
    final ServicoRepository catalogo = mock(ServicoRepository.class);
    final EmpresaService empresas = mock(EmpresaService.class);
    final UsuarioAutenticadoService usuario = mock(UsuarioAutenticadoService.class);
    final ReceitaRepository receitas = mock(ReceitaRepository.class);
    final com.agencia.financeiro.cliente.service.ClienteService clientes = mock(com.agencia.financeiro.cliente.service.ClienteService.class);
    final OrcamentoService service = new OrcamentoService(repository, empresas, usuario, receitas, catalogo, clientes, mock(com.agencia.financeiro.projeto.dao.ProjetoRepository.class));
    final Empresa empresa = new Empresa();
    final Orcamento existente = new Orcamento();
    final Servico servico = new Servico();

    @BeforeEach void preparar() {
        empresa.setId(7L);
        var cliente = new com.agencia.financeiro.cliente.model.Cliente(); cliente.setId(3L); cliente.setEmpresa(empresa); existente.setCliente(cliente);
        when(clientes.validarVinculo(3L,7L)).thenReturn(cliente); existente.setId(10L); existente.setEmpresa(empresa);
        existente.setDescricao("Antigo"); existente.setValorSugerido(BigDecimal.TEN);
        servico.setId(2L); servico.setEmpresa(empresa);
        when(usuario.exigirEditor(anyString())).thenReturn(new UsuarioAutenticado(1L,7L,"admin"));
        when(usuario.exigirUsuarioAtual()).thenReturn(new UsuarioAutenticado(1L,7L,"admin"));
        when(empresas.obterReferencia(7L)).thenReturn(empresa);
        when(repository.buscarParaAtualizacaoPorIdEEmpresaId(10L,7L)).thenReturn(Optional.of(existente));
        when(repository.buscarPorIdEEmpresaId(10L,7L)).thenReturn(Optional.of(existente));
        when(repository.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));
        when(catalogo.buscarParaAtualizacaoPorIdEEmpresaId(2L,7L)).thenReturn(Optional.of(servico));
    }
    OrcamentoServicoRequest item(Long id, String quantidade, String preco) {
        var item = new OrcamentoServicoRequest(); item.setId(id); item.setServicoId(2L);
        item.setDescricao("Contrato"); item.setQuantidade(new BigDecimal(quantidade));
        item.setValorUnitario(new BigDecimal(preco)); return item;
    }
    OrcamentoRequest request(OrcamentoServicoRequest... itens) {
        var r = new OrcamentoRequest(); r.setClienteId(3L); r.setDescricao("Proposta"); r.setValorFinal(null);
        r.setServicos(Arrays.asList(itens)); return r;
    }
    void historico() {
        var linha = new OrcamentoServico(); linha.setId(50L); linha.setOrcamento(existente);
        linha.setEmpresa(empresa); linha.setServico(servico); linha.setDescricao("Contrato antigo");
        linha.setQuantidade(BigDecimal.ONE); linha.setValorUnitario(BigDecimal.TEN);
        existente.getServicos().add(linha);
    }
    @Test void somaSubtotaisArredondadosEPermiteRepeticao() {
        var r = service.criar(request(item(null,"1.005","1"),item(null,"2","3")));
        assertThat(r.valorSugerido()).isEqualByComparingTo("7.01");
        assertThat(r.servicos()).extracting(OrcamentoServicoResponse::ordem).containsExactly(0,1);
        assertThat(r.servicos().getFirst().subtotal()).isEqualByComparingTo("1.01");
        verify(catalogo,times(1)).buscarParaAtualizacaoPorIdEEmpresaId(2L,7L);
    }
    @Test void valorFinalNegociadoNaoAlteraSomaSugerida() {
        var request = request(item(null,"2","10")); request.setValorFinal(new BigDecimal("15.50"));
        var resposta = service.criar(request);
        assertThat(resposta.valorSugerido()).isEqualByComparingTo("20");
        assertThat(resposta.valorFinal()).isEqualByComparingTo("15.50");
        request.setValorFinal(null);
        assertThat(service.criar(request).valorFinal()).isEqualByComparingTo("20");
        request.setValorFinal(BigDecimal.ZERO);
        assertThatThrownBy(() -> service.criar(request)).isInstanceOf(ExcecaoApi.class);
    }
    @Test void clienteObrigatorioEMesmaEmpresa() {
        var request = request(item(null,"1","10")); request.setClienteId(null);
        assertThatThrownBy(() -> service.criar(request)).isInstanceOf(ExcecaoApi.class);
        request.setClienteId(99L);
        when(clientes.validarVinculo(99L,7L)).thenThrow(new ExcecaoApi(org.springframework.http.HttpStatus.UNPROCESSABLE_ENTITY,"Cliente nao encontrado nesta empresa."));
        assertThatThrownBy(() -> service.criar(request)).isInstanceOf(ExcecaoApi.class);
        verify(repository,never()).saveAndFlush(any()); verifyNoInteractions(catalogo);
    }
    @Test void postExigeComposicao() {
        assertThatThrownBy(() -> service.criar(new OrcamentoRequest())).isInstanceOf(ExcecaoApi.class);
        assertThatThrownBy(() -> service.criar(request())).isInstanceOf(ExcecaoApi.class);
        verify(repository,never()).saveAndFlush(any());
    }
    @Test void tenantErradoOuInativoNaoPersistem() {
        when(catalogo.buscarParaAtualizacaoPorIdEEmpresaId(2L,7L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.criar(request(item(null,"1","1")))).isInstanceOf(ExcecaoApi.class);
        when(catalogo.buscarParaAtualizacaoPorIdEEmpresaId(2L,7L)).thenReturn(Optional.of(servico));
        servico.setAtivo(false);
        assertThatThrownBy(() -> service.criar(request(item(null,"1","1")))).isInstanceOf(ExcecaoApi.class);
        verify(repository,never()).saveAndFlush(any());
    }
    @Test void omissaoPreservaHistoricoERecalculaSemReceitas() {
        historico(); servico.setAtivo(false);
        var r = new OrcamentoRequest(); r.setClienteId(3L); r.setDescricao("Editado"); r.setValorFinal(null);
        assertThat(service.atualizar(10L,r).valorSugerido()).isEqualByComparingTo("10");
        assertThat(existente.getServicos().getFirst().getDescricao()).isEqualTo("Contrato antigo");
        verifyNoInteractions(receitas,catalogo);
    }
    @Test void editaInativoSomentePorIdDeLinhaValido() {
        historico(); servico.setAtivo(false);
        assertThat(service.atualizar(10L,request(item(50L,"2","7"))).valorSugerido()).isEqualByComparingTo("14");
        assertThat(existente.getServicos().getFirst().getId()).isEqualTo(50L);
        assertThatThrownBy(() -> service.atualizar(10L,request(item(null,"1","1")))).isInstanceOf(ExcecaoApi.class);
        assertThatThrownBy(() -> service.atualizar(10L,request(item(99L,"1","1")))).isInstanceOf(ExcecaoApi.class);
    }
    @Test void legadoEditaTotalMigraENaoVoltaAVazio() {
        var r = new OrcamentoRequest(); r.setClienteId(3L); r.setDescricao("Legado"); r.setValorFinal(null);
        assertThat(service.atualizar(10L,r).valorSugerido()).isEqualByComparingTo("10");
        service.atualizar(10L,request(item(null,"1","5")));
        assertThatThrownBy(() -> service.atualizar(10L,request())).isInstanceOf(ExcecaoApi.class);
    }
    @ParameterizedTest @ValueSource(strings={"0","-1","10000000000","0.001"})
    void rejeitaTotalFinalInvalido(String preco) {
        assertThatThrownBy(() -> service.criar(request(item(null,"1",preco)))).isInstanceOf(ExcecaoApi.class);
        verify(repository,never()).saveAndFlush(any());
    }
    @Test void rejeitaEscalaOverflowESomaSemAlterarAgregado() {
        historico();
        for (var item : List.of(item(50L,"1.0001","1"),item(50L,"1000000000","1"),
                item(50L,"999999999.999","9999999999.99"),item(50L,"1","1.001"))) {
            assertThatThrownBy(() -> service.atualizar(10L,request(item))).isInstanceOf(ExcecaoApi.class);
            assertThat(existente.getDescricao()).isEqualTo("Antigo");
            assertThat(existente.getServicos().getFirst().getValorUnitario()).isEqualByComparingTo("10");
        }
        assertThatThrownBy(() -> service.criar(request(item(null,"1","9999999999.99"), item(null,"1","1"))))
                .isInstanceOf(ExcecaoApi.class);
    }
    @Test void removeReordenaPreservandoIdsEFlushAntesDasOrdensFinais() {
        historico(); var outra = new OrcamentoServico(); outra.setId(51L); outra.setEmpresa(empresa);
        outra.setOrcamento(existente); outra.setServico(servico); outra.setOrdem(1);
        outra.setQuantidade(BigDecimal.ONE); outra.setValorUnitario(BigDecimal.ONE); existente.getServicos().add(outra);
        service.atualizar(10L,request(item(51L,"1","2"),item(50L,"1","3")));
        assertThat(existente.getServicos()).extracting(OrcamentoServico::getId).containsExactly(51L,50L);
        verify(repository).flush();
        service.atualizar(10L,request(item(50L,"1","4")));
        assertThat(existente.getServicos()).extracting(OrcamentoServico::getId).containsExactly(50L);
    }
    @Test void detalheIncluiLinhasMasResumoNaoCarregaColecao() {
        historico();
        assertThat(service.buscar(10L).servicos()).hasSize(1);
        var resumo = mock(Orcamento.class);
        when(resumo.getEmpresa()).thenReturn(empresa);
        when(resumo.getCliente()).thenReturn(existente.getCliente());
        when(resumo.getStatus()).thenReturn(com.agencia.financeiro.orcamento.enums.OrcamentoStatus.PENDENTE);
        when(repository.pesquisar(eq(7L),any(),any(),any(),any())).thenReturn(List.of(resumo));
        assertThat(service.listar(null,"todos",null,null,null).getFirst().servicos()).isNull();
        verify(resumo,never()).getServicos();
    }
    @Test void catalogoNaoReescreveContratoEReceitaExistenteNaoMuda() {
        historico(); servico.setNome("Novo nome"); servico.setPrecoBase(new BigDecimal("200"));
        var r = service.buscar(10L);
        assertThat(r.servicos().getFirst().descricao()).isEqualTo("Contrato antigo");
        assertThat(r.servicos().getFirst().valorUnitario()).isEqualByComparingTo("10");
        service.atualizar(10L,request(item(50L,"1","5")));
        verifyNoInteractions(receitas);
    }
    @Test void jsonNullRejeitadoMasOmissaoDistinta() throws Exception {
        var mapper = JsonMapper.builder().build();
        assertThatThrownBy(() -> mapper.readValue("{\"servicos\":null}",OrcamentoRequest.class))
                .isInstanceOf(com.fasterxml.jackson.databind.exc.InvalidNullException.class);
        assertThat(mapper.readValue("{}",OrcamentoRequest.class).isServicosInformados()).isFalse();
    }
    @Test void empresaNulaRejeitadaAntesDoCatalogo() {
        when(usuario.exigirEditor(anyString())).thenReturn(new UsuarioAutenticado(1L,null,"admin"));
        assertThatThrownBy(() -> service.criar(request(item(null,"1","1")))).isInstanceOf(ExcecaoApi.class);
        verifyNoInteractions(catalogo,empresas);
    }
    @Test void ordenaLocksDeCatalogoMesmoComListaInvertida() {
        var outro = new Servico(); outro.setId(1L); outro.setEmpresa(empresa);
        when(catalogo.buscarParaAtualizacaoPorIdEEmpresaId(1L,7L)).thenReturn(Optional.of(outro));
        var segundo = item(null,"1","1"); segundo.setServicoId(1L);
        service.atualizar(10L,request(item(null,"1","1"),segundo));
        var ordem = inOrder(repository,catalogo);
        ordem.verify(repository).buscarParaAtualizacaoPorIdEEmpresaId(10L,7L);
        ordem.verify(catalogo).buscarParaAtualizacaoPorIdEEmpresaId(1L,7L);
        ordem.verify(catalogo).buscarParaAtualizacaoPorIdEEmpresaId(2L,7L);
    }
    @Test void naoRepeteIdDaLinhaNemTrocaSeuServico() {
        historico();
        assertThatThrownBy(() -> service.atualizar(10L,request(item(50L,"1","1"),item(50L,"1","2"))))
                .isInstanceOf(ExcecaoApi.class);
        var trocado = item(50L,"1","1"); trocado.setServicoId(3L);
        assertThatThrownBy(() -> service.atualizar(10L,request(trocado))).isInstanceOf(ExcecaoApi.class);
        verify(repository,never()).flush();
    }
    @Test void falhaDePersistenciaPropagaConflitoEOperacaoEhTransacional() throws Exception {
        when(repository.saveAndFlush(any())).thenThrow(new org.springframework.dao.DataIntegrityViolationException("conflito"));
        assertThatThrownBy(() -> service.criar(request(item(null,"1","1")))).isInstanceOf(ExcecaoApi.class);
        assertThat(OrcamentoService.class.getMethod("atualizar",Long.class,OrcamentoRequest.class)
                .isAnnotationPresent(org.springframework.transaction.annotation.Transactional.class)).isTrue();
    }
}

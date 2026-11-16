package com.agencia.financeiro.compartilhado.service;

import com.agencia.financeiro.categoria.service.CategoriaService;
import com.agencia.financeiro.cliente.service.ClienteService;
import com.agencia.financeiro.despesa.service.DespesaConsultaService;
import com.agencia.financeiro.empresa.service.EmpresaService;
import com.agencia.financeiro.projeto.service.ProjetoService;
import com.agencia.financeiro.receita.service.ReceitaConsultaService;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.agencia.financeiro.receita.service.ReceitaService;
import com.agencia.financeiro.despesa.service.DespesaService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import com.agencia.financeiro.categoria.dao.CategoriaRepository;
import com.agencia.financeiro.despesa.dao.DespesaRepository;
import com.agencia.financeiro.projeto.dao.ProjetoRepository;
import com.agencia.financeiro.receita.dao.ReceitaRepository;
import com.agencia.financeiro.despesa.dto.CadastroDespesaRequest;
import com.agencia.financeiro.receita.dto.CadastroReceitaRequest;
import com.agencia.financeiro.despesa.dto.DespesaResponse;
import com.agencia.financeiro.receita.dto.ReceitaResponse;
import com.agencia.financeiro.categoria.enums.TipoCategoria;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import com.agencia.financeiro.categoria.model.Categoria;
import com.agencia.financeiro.cliente.model.Cliente;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.projeto.model.Projeto;
import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;

class ServicosFinanceirosTest {
    private final ReceitaRepository receitas = mock(ReceitaRepository.class);
    private final DespesaRepository despesas = mock(DespesaRepository.class);
    private final ProjetoRepository projetos = mock(ProjetoRepository.class);
    private final CategoriaRepository categorias = mock(CategoriaRepository.class);
    private final UsuarioAutenticadoService usuarioAtual = mock(UsuarioAutenticadoService.class);
    private final ProjetoService servicoProjeto =
            new ProjetoService(projetos,
                    mock(ClienteService.class),
                    mock(EmpresaService.class), usuarioAtual);
    private final CategoriaService servicoCategoria =
            new CategoriaService(categorias,
                    mock(EmpresaService.class), usuarioAtual,
                    mock(ReceitaConsultaService.class),
                    mock(DespesaConsultaService.class));
    private final ReceitaService servicoReceita = new ReceitaService(receitas, servicoProjeto, servicoCategoria, usuarioAtual,
            mock(com.agencia.financeiro.orcamento.dao.OrcamentoRepository.class));
    private final DespesaService servicoDespesa = new DespesaService(despesas, servicoProjeto, servicoCategoria, usuarioAtual);

    private Empresa empresa;
    private Projeto projeto;
    private Categoria categoria;

    @BeforeEach
    void prepararEmpresa() {
        UsuarioAutenticado usuarioAutenticado = new UsuarioAutenticado(1L, 11L, "owner");
        when(usuarioAtual.exigirUsuarioAtual()).thenReturn(usuarioAutenticado);
        when(usuarioAtual.exigirEditor()).thenReturn(usuarioAutenticado);
        empresa = new Empresa();
        ReflectionTestUtils.setField(empresa, "id", 11L);
        Cliente cliente = new Cliente();
        ReflectionTestUtils.setField(cliente, "id", 20L);
        cliente.setNome("Cliente da agencia");
        cliente.setEmpresa(empresa);
        projeto = new Projeto();
        ReflectionTestUtils.setField(projeto, "id", 30L);
        projeto.setEmpresa(empresa);
        projeto.setCliente(cliente);
        projeto.setNome("Campanha");
        categoria = new Categoria();
        ReflectionTestUtils.setField(categoria, "id", 40L);
        categoria.setEmpresa(empresa);
        categoria.setNome("Servicos");
        categoria.setAtivo(true);
        when(projetos.buscarPorIdEEmpresaId(30L, 11L)).thenReturn(Optional.of(projeto));
        when(categorias.buscarParaAtualizacaoPorIdEEmpresaId(40L, 11L)).thenReturn(Optional.of(categoria));
    }

    @Test
    void criaParcelasReceitaEmGrupoUnicoComValoresExatos() {
        categoria.setTipo(TipoCategoria.RECEITA);
        when(receitas.saveAllAndFlush(anyList())).thenAnswer(invocacao -> invocacao.getArgument(0));
        CadastroReceitaRequest requisicao = new CadastroReceitaRequest();
        requisicao.setProjetoId(30L);
        requisicao.setCategoriaId(40L);
        requisicao.setValorTotal(new BigDecimal("100.00"));
        requisicao.setDataVencimento(LocalDate.of(2026, 1, 31));
        requisicao.setQuantidadeParcelas(3);
        requisicao.setDescricao("  Consultoria  ");

        List<ReceitaResponse> resultado = servicoReceita.criar(requisicao);

        assertEquals(List.of(new BigDecimal("33.34"), new BigDecimal("33.33"), new BigDecimal("33.33")),
                resultado.stream().map(ReceitaResponse::valor).toList());
        assertEquals(LocalDate.of(2026, 3, 31), resultado.get(2).dataVencimento());
        assertEquals(1L, resultado.stream().map(ReceitaResponse::grupoParcelamentoId).distinct().count());
        assertTrue(resultado.stream().allMatch(linha -> linha.empresaId().equals(11L) && linha.clienteId().equals(20L)));
        assertEquals("Consultoria", resultado.getFirst().descricao());
        verify(categorias).buscarParaAtualizacaoPorIdEEmpresaId(40L, 11L);
    }

    @Test
    void criaParcelasDespesaComMesmasRegrasCalendario() {
        categoria.setTipo(TipoCategoria.DESPESA);
        when(despesas.saveAllAndFlush(anyList())).thenAnswer(invocacao -> invocacao.getArgument(0));
        CadastroDespesaRequest requisicao = new CadastroDespesaRequest();
        requisicao.setProjetoId(30L);
        requisicao.setCategoriaId(40L);
        requisicao.setValorTotal(new BigDecimal("100.00"));
        requisicao.setDataVencimento(LocalDate.of(2026, 1, 31));
        requisicao.setQuantidadeParcelas(3);
        requisicao.setDescricao("Software");

        List<DespesaResponse> resultado = servicoDespesa.criar(requisicao);

        assertEquals(new BigDecimal("100.00"),
                resultado.stream().map(DespesaResponse::valor).reduce(BigDecimal.ZERO, BigDecimal::add));
        assertEquals(LocalDate.of(2026, 2, 28), resultado.get(1).dataVencimento());
        assertEquals(LocalDate.of(2026, 3, 31), resultado.get(2).dataVencimento());
        verify(categorias).buscarParaAtualizacaoPorIdEEmpresaId(40L, 11L);
    }

    @Test
    void rejeitaProjetoDeOutraEmpresaAntesDeGravar() {
        CadastroReceitaRequest requisicao = new CadastroReceitaRequest();
        requisicao.setProjetoId(999L);
        requisicao.setCategoriaId(40L);
        when(projetos.buscarPorIdEEmpresaId(999L, 11L)).thenReturn(Optional.empty());

        assertThrows(ExcecaoApi.class, () -> servicoReceita.criar(requisicao));
        verify(projetos).buscarPorIdEEmpresaId(999L, 11L);
        verifyNoInteractions(receitas);
    }

    @Test
    void rejeitaProjetoComClienteDeOutraEmpresaComMesmo422() {
        Empresa outraEmpresa = new Empresa();
        outraEmpresa.setId(99L);
        projeto.getCliente().setEmpresa(outraEmpresa);
        CadastroReceitaRequest requisicao = new CadastroReceitaRequest();
        requisicao.setProjetoId(30L);
        requisicao.setCategoriaId(40L);
        ExcecaoApi excecao = assertThrows(ExcecaoApi.class, () -> servicoReceita.criar(requisicao));
        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, excecao.getStatus());
        assertEquals("Projeto nao encontrado nesta empresa.", excecao.getMessage());
        verifyNoInteractions(receitas, categorias);
    }

    @Test
    void rejeitaCategoriaInativaOuTipoIncorretoAntesDeGravar() {
        CadastroReceitaRequest requisicao = new CadastroReceitaRequest();
        requisicao.setProjetoId(30L);
        requisicao.setCategoriaId(40L);
        categoria.setTipo(TipoCategoria.DESPESA);
        assertThrows(ExcecaoApi.class, () -> servicoReceita.criar(requisicao));
        categoria.setTipo(TipoCategoria.RECEITA);
        categoria.setAtivo(false);
        assertThrows(ExcecaoApi.class, () -> servicoReceita.criar(requisicao));
        verifyNoInteractions(receitas);
    }

    @Test
    void leEExcluiSomenteNaEmpresaAutenticada() {
        when(receitas.buscarPorIdEEmpresaId(77L, 11L)).thenReturn(Optional.empty());
        assertThrows(ExcecaoApi.class, () -> servicoReceita.buscar(77L));
        verify(receitas).buscarPorIdEEmpresaId(77L, 11L);
        UUID grupoId = UUID.randomUUID();
        when(despesas.excluirGrupo(grupoId, 11L)).thenReturn(0);
        assertThrows(ExcecaoApi.class, () -> servicoDespesa.excluirGrupo(grupoId));
        verify(despesas).excluirGrupo(grupoId, 11L);
    }

    @Test
    void verificaPermissaoAntesDeLerOuAlterarDados() {
        when(usuarioAtual.exigirEditor()).thenThrow(new ExcecaoApi(HttpStatus.FORBIDDEN, "Sem permissao."));
        assertThrows(ExcecaoApi.class, () -> servicoReceita.criar(new CadastroReceitaRequest()));
        assertThrows(ExcecaoApi.class, () -> servicoDespesa.excluirGrupo(UUID.randomUUID()));
        verifyNoInteractions(receitas, despesas, projetos, categorias);
    }
}

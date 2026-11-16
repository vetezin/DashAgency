package com.agencia.financeiro.compartilhado.service;

import com.agencia.financeiro.compartilhado.model.TotaisLancamentos;
import com.agencia.financeiro.despesa.service.DespesaConsultaService;
import com.agencia.financeiro.empresa.service.EmpresaService;
import com.agencia.financeiro.receita.service.ReceitaConsultaService;
import org.assertj.core.api.Assertions;
import org.mockito.Mockito;
import com.agencia.financeiro.categoria.dao.CategoriaRepository;
import com.agencia.financeiro.cliente.dao.ClienteRepository;
import com.agencia.financeiro.projeto.dao.ProjetoRepository;
import com.agencia.financeiro.categoria.dto.CategoriaRequest;
import com.agencia.financeiro.cliente.dto.ClienteRequest;
import com.agencia.financeiro.projeto.dto.ProjetoRequest;
import com.agencia.financeiro.categoria.enums.TipoCategoria;
import com.agencia.financeiro.projeto.enums.StatusProjeto;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import com.agencia.financeiro.categoria.model.Categoria;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.categoria.service.CategoriaService;
import com.agencia.financeiro.cliente.service.ClienteService;
import com.agencia.financeiro.projeto.service.ProjetoService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ServicosCadastroTest {
    private final ClienteRepository clientes = mock(ClienteRepository.class);
    private final ProjetoRepository projetos = mock(ProjetoRepository.class);
    private final CategoriaRepository categorias = mock(CategoriaRepository.class);
    private final EmpresaService empresas = mock(EmpresaService.class);
    private final ReceitaConsultaService receitas = mock(ReceitaConsultaService.class);
    private final DespesaConsultaService despesas = mock(DespesaConsultaService.class);
    private final UsuarioAutenticadoService usuarioAtual = new UsuarioAutenticadoService();
    private final ClienteService servicoCliente = new ClienteService(clientes, empresas, usuarioAtual);
    private final ProjetoService servicoProjeto = new ProjetoService(projetos, servicoCliente, empresas, usuarioAtual);
    private final CategoriaService servicoCategoria = new CategoriaService(categorias, empresas, usuarioAtual, receitas, despesas);

    @BeforeEach
    void autenticar() {
        iniciarSessao("owner");
    }

    @AfterEach
    void limparSessao() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void buscaTextualNaoCorrespondeATodosDocumentos() {
        servicoCliente.listar("Alpha", "all");
        verify(clientes).pesquisar(10L, "%alpha%", null, null);
    }

    @Test
    void buscaDocumentoFormatadoUsaApenasDigitos() {
        servicoCliente.listar("529.982.247-25", "active");
        verify(clientes).pesquisar(10L, "%529.982.247-25%", "%52998224725%", true);
    }

    @Test
    void impedeLeituraClienteDeOutraEmpresa() {
        when(clientes.buscarPorIdEEmpresaId(99L, 10L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> servicoCliente.buscar(99L))
                .isInstanceOfSatisfying(ExcecaoApi.class,
                        excecao -> Assertions.assertThat(excecao.getStatus())
                                .isEqualTo(HttpStatus.NOT_FOUND));
        verify(clientes).buscarPorIdEEmpresaId(99L, 10L);
        verify(clientes, never()).findById(any());
    }

    @Test
    void impedeMembrosDeAlterarCadastros() {
        iniciarSessao("member");
        ClienteRequest cliente = new ClienteRequest("Maria", "Acme", "52998224725", "maria@example.com",
                "11999999999", null, null, true);
        assertThatThrownBy(() -> servicoCliente.criar(cliente))
                .isInstanceOf(ExcecaoApi.class).hasMessage("Voce nao possui permissao para alterar clientes.");
        assertThatThrownBy(() -> servicoProjeto.excluir(1L))
                .isInstanceOf(ExcecaoApi.class).hasMessage("Voce nao possui permissao para alterar projetos.");
        assertThatThrownBy(() -> servicoCategoria.alterarStatus(1L, false))
                .isInstanceOf(ExcecaoApi.class).hasMessage("Voce nao possui permissao para alterar categorias.");
        verifyNoInteractions(clientes, projetos, categorias, empresas);
    }

    @Test
    void impedeVinculoProjetoComClienteDeOutraEmpresa() {
        when(clientes.buscarPorIdEEmpresaId(20L, 10L)).thenReturn(Optional.empty());
        ProjetoRequest requisicao = new ProjetoRequest(20L, "Campanha", BigDecimal.TEN,
                BigDecimal.ZERO, StatusProjeto.ATIVO, null);
        assertThatThrownBy(() -> servicoProjeto.criar(requisicao))
                .isInstanceOf(ExcecaoApi.class).hasMessage("Cliente nao encontrado nesta empresa.");
        verify(projetos, never()).saveAndFlush(any());
        verify(clientes).buscarPorIdEEmpresaId(20L, 10L);
    }

    @Test
    void impedeAlterarTipoCategoriaComLancamentos() {
        Empresa empresa = new Empresa();
        empresa.setId(10L);
        Categoria categoria = new Categoria();
        categoria.setId(30L);
        categoria.setEmpresa(empresa);
        categoria.setNome("Servicos");
        categoria.setTipo(TipoCategoria.RECEITA);
        TotaisLancamentos totais = mock(TotaisLancamentos.class);
        when(totais.getQuantidadeLancamentos()).thenReturn(1L);
        when(categorias.buscarParaAtualizacaoPorIdEEmpresaId(30L, 10L)).thenReturn(Optional.of(categoria));
        when(receitas.calcularTotaisPorCategoria(10L, 30L)).thenReturn(totais);
        when(despesas.calcularTotaisPorCategoria(10L, 30L)).thenReturn(totais);
        assertThatThrownBy(() -> servicoCategoria.atualizar(30L,
                new CategoriaRequest("Servicos", TipoCategoria.DESPESA, true)))
                .isInstanceOf(ExcecaoApi.class)
                .hasMessage("O tipo de uma categoria com lancamentos vinculados nao pode ser alterado.");
        verify(categorias, never()).saveAndFlush(any());
    }

    @Test
    void combinaTotaisDosDoisDonosComMesmoTenantECategoria() {
        Empresa empresa = new Empresa();
        empresa.setId(10L);
        Categoria categoria = new Categoria();
        categoria.setId(30L);
        categoria.setEmpresa(empresa);
        var totaisReceitas = mock(TotaisLancamentos.class);
        var totaisDespesas = mock(TotaisLancamentos.class);
        when(totaisReceitas.getQuantidadeLancamentos()).thenReturn(2L);
        when(totaisReceitas.getValorTotal()).thenReturn(new BigDecimal("10.50"));
        when(totaisDespesas.getQuantidadeLancamentos()).thenReturn(3L);
        when(totaisDespesas.getValorTotal()).thenReturn(new BigDecimal("20.25"));
        when(categorias.buscarPorIdEEmpresaId(30L, 10L)).thenReturn(Optional.of(categoria));
        when(receitas.calcularTotaisPorCategoria(10L, 30L)).thenReturn(totaisReceitas);
        when(despesas.calcularTotaisPorCategoria(10L, 30L)).thenReturn(totaisDespesas);
        var resposta = servicoCategoria.buscar(30L);
        Assertions.assertThat(resposta.quantidadeLancamentos()).isEqualTo(5L);
        Assertions.assertThat(resposta.valorTotal()).isEqualByComparingTo("30.75");
        verify(receitas).calcularTotaisPorCategoria(10L, 30L);
        verify(despesas).calcularTotaisPorCategoria(10L, 30L);
    }

    @Test
    void preservaConflitoDependenciaAoExcluirCategoria() {
        Categoria categoria = new Categoria();
        when(categorias.buscarParaAtualizacaoPorIdEEmpresaId(30L, 10L)).thenReturn(Optional.of(categoria));
        Mockito.doThrow(new DataIntegrityViolationException("foreign key"))
                .when(categorias).flush();
        assertThatThrownBy(() -> servicoCategoria.excluir(30L)).isInstanceOf(ExcecaoApi.class)
                .hasMessage("Esta categoria possui lancamentos vinculados. Desative-a em vez de excluir.");
    }

    private void iniciarSessao(String perfil) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new UsuarioAutenticado(1L, 10L, perfil), null, List.of()));
    }
}

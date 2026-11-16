package com.agencia.financeiro.compartilhado;

import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.cliente.dao.ClienteRepository;
import com.agencia.financeiro.cliente.model.Cliente;
import com.agencia.financeiro.cliente.service.ClienteService;
import com.agencia.financeiro.compartilhado.dto.PaginaResponse;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.empresa.service.EmpresaService;
import com.agencia.financeiro.receita.dao.ReceitaRepository;
import com.agencia.financeiro.receita.enums.StatusReceita;
import com.agencia.financeiro.receita.service.ReceitaService;
import com.agencia.financeiro.projeto.service.ProjetoService;
import com.agencia.financeiro.categoria.service.CategoriaService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class PaginacaoPortuguesTest {
    @Test void paginaInvalidaRetornaMensagemPortuguesa() {
        for (int[] entrada : new int[][]{{0,20},{-1,20},{1,0},{1,-1},{1,101}}) {
            assertThatThrownBy(() -> PaginaResponse.solicitar(entrada[0], entrada[1]))
                .isInstanceOf(ExcecaoApi.class).hasMessageContaining("Paginacao invalida");
        }
    }

    @Test void envelopeMantemPaginaVaziaForaIntervaloETotais() {
        var resposta = PaginaResponse.dePagina(new PageImpl<>(List.of(), PageRequest.of(9,20), 21));
        assertThat(resposta.itens()).isEmpty();
        assertThat(resposta.pagina()).isEqualTo(10);
        assertThat(resposta.totalItens()).isEqualTo(21);
        assertThat(resposta.totalPaginas()).isEqualTo(2);
        assertThat(PaginaResponse.dePagina(new PageImpl<>(List.of(), PageRequest.of(0,20), 0)).totalPaginas()).isZero();
    }

    @Test void clientesAplicamEmpresaEFiltroAntesDaPaginacao() {
        var repositorio = mock(ClienteRepository.class);
        var atual = mock(UsuarioAutenticadoService.class);
        when(atual.exigirUsuarioAtual()).thenReturn(new UsuarioAutenticado(1L, 9L, "owner"));
        var empresa = new Empresa(); empresa.setId(9L);
        var cliente = new Cliente(); cliente.setId(21L); cliente.setEmpresa(empresa); cliente.setNome("Busca");
        when(repositorio.pesquisar(eq(9L), eq("%busca%"), isNull(), eq(true), any(Pageable.class)))
            .thenAnswer(i -> new PageImpl<>(List.of(cliente), i.getArgument(4), 21));
        var resposta = new ClienteService(repositorio, mock(EmpresaService.class), atual).listar("Busca", "ativo", 2, 20);
        assertThat(resposta.itens().getFirst().empresaId()).isEqualTo(9L);
        assertThat(resposta.pagina()).isEqualTo(2);
        assertThat(resposta.totalItens()).isEqualTo(21);
        verify(repositorio).pesquisar(9L, "%busca%", null, true, PageRequest.of(1,20));
        verify(repositorio, never()).pesquisar(anyLong(), any(), any(), any());
    }

    @Test void totaisReceitasUsamAgregacaoCompletaNaoPagina() {
        var repositorio = mock(ReceitaRepository.class);
        var atual = mock(UsuarioAutenticadoService.class);
        when(atual.exigirUsuarioAtual()).thenReturn(new UsuarioAutenticado(1L,9L,"owner"));
        when(repositorio.pesquisar(eq(9L), eq("Busca"), isNull(), eq(2L), eq(3L), any(Pageable.class)))
            .thenAnswer(i -> new PageImpl<>(List.of(), i.getArgument(5), 0));
        when(repositorio.somarFiltrado(9L,"Busca",null,2L,3L)).thenReturn(new BigDecimal("500.00"));
        when(repositorio.somarFiltrado(9L,"Busca",StatusReceita.RECEBIDA,2L,3L)).thenReturn(new BigDecimal("200.00"));
        when(repositorio.somarFiltrado(9L,"Busca",StatusReceita.PENDENTE,2L,3L)).thenReturn(new BigDecimal("300.00"));
        when(repositorio.somarFiltrado(9L,"Busca",StatusReceita.CANCELADA,2L,3L)).thenReturn(BigDecimal.ZERO);
        var resposta = new ReceitaService(repositorio, mock(ProjetoService.class), mock(CategoriaService.class), atual,
            mock(com.agencia.financeiro.orcamento.dao.OrcamentoRepository.class)).listar("Busca","todos",2L,3L,2,20);
        assertThat(resposta.itens()).isEmpty();
        assertThat(resposta.totais().get("total")).isEqualByComparingTo("500.00");
        assertThat(resposta.totais().get("recebido")).isEqualByComparingTo("200.00");
        assertThat(resposta.totais().get("pendente")).isEqualByComparingTo("300.00");
    }
}

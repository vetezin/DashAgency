package com.agencia.financeiro.projeto;

import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.cliente.model.Cliente;
import com.agencia.financeiro.cliente.service.ClienteService;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.empresa.service.EmpresaService;
import com.agencia.financeiro.projeto.dao.ProjetoRepository;
import com.agencia.financeiro.projeto.dto.ProjetoRequest;
import com.agencia.financeiro.projeto.enums.StatusProjeto;
import com.agencia.financeiro.projeto.service.ProjetoService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProjetoFaseUmTest {
    @Test void cancelamentoExigeMotivoLongoENaoPermiteReabrir() {
        var repository = mock(ProjetoRepository.class);
        var usuario = mock(UsuarioAutenticadoService.class);
        when(usuario.exigirEditor(anyString())).thenReturn(new UsuarioAutenticado(1L,7L,"admin"));
        var empresa = new Empresa(); empresa.setId(7L);
        var cliente = new Cliente(); cliente.setId(2L); cliente.setEmpresa(empresa);
        var projeto = new com.agencia.financeiro.projeto.model.Projeto(); projeto.setId(10L); projeto.setEmpresa(empresa); projeto.setCliente(cliente);
        when(repository.buscarParaAtualizacaoPorIdEEmpresaId(10L,7L)).thenReturn(java.util.Optional.of(projeto));
        when(repository.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));
        var service = new ProjetoService(repository,mock(ClienteService.class),mock(EmpresaService.class),usuario);
        assertThatThrownBy(() -> service.alterarStatus(10L,StatusProjeto.CANCELADO," "+"a".repeat(49)+" ")).isInstanceOf(com.agencia.financeiro.compartilhado.exception.ExcecaoApi.class);
        var resposta = service.alterarStatus(10L,StatusProjeto.CANCELADO," "+"a".repeat(50)+" ");
        assertThat(resposta.motivoCancelamento()).hasSize(50);
        assertThatThrownBy(() -> service.alterarStatus(10L,StatusProjeto.ATIVO)).isInstanceOf(com.agencia.financeiro.compartilhado.exception.ExcecaoApi.class);
    }
    @Test void convertidoNaoExcluiNemTrocaCliente() {
        var repository = mock(ProjetoRepository.class);
        var usuario = mock(UsuarioAutenticadoService.class);
        when(usuario.exigirEditor(anyString())).thenReturn(new UsuarioAutenticado(1L,7L,"admin"));
        var cliente = new Cliente(); cliente.setId(2L);
        var projeto = new com.agencia.financeiro.projeto.model.Projeto(); projeto.setCliente(cliente);
        projeto.setOrcamento(new com.agencia.financeiro.orcamento.model.Orcamento());
        when(repository.buscarParaAtualizacaoPorIdEEmpresaId(10L,7L)).thenReturn(java.util.Optional.of(projeto));
        var service = new ProjetoService(repository,mock(ClienteService.class),mock(EmpresaService.class),usuario);
        assertThatThrownBy(() -> service.excluir(10L)).isInstanceOf(com.agencia.financeiro.compartilhado.exception.ExcecaoApi.class);
        assertThatThrownBy(() -> service.atualizar(10L,new ProjetoRequest(3L,"Troca",BigDecimal.ZERO,BigDecimal.ZERO,StatusProjeto.ATIVO,null))).isInstanceOf(com.agencia.financeiro.compartilhado.exception.ExcecaoApi.class);
        verify(repository,never()).delete(any()); verify(repository,never()).saveAndFlush(any());
    }
    @Test void membroCriaProjetoManualSemprePlanejado() {
        var repository = mock(ProjetoRepository.class);
        var clientes = mock(ClienteService.class);
        var empresas = mock(EmpresaService.class);
        var usuario = mock(UsuarioAutenticadoService.class);
        when(usuario.exigirUsuarioAtual()).thenReturn(new UsuarioAutenticado(1L,7L,"member"));
        when(usuario.exigirEditor(anyString())).thenThrow(new com.agencia.financeiro.compartilhado.exception.ExcecaoApi(org.springframework.http.HttpStatus.FORBIDDEN,"Sem permissao"));
        var empresa = new Empresa(); empresa.setId(7L);
        var cliente = new Cliente(); cliente.setId(2L); cliente.setEmpresa(empresa);
        when(empresas.obterReferencia(7L)).thenReturn(empresa);
        when(clientes.validarVinculo(2L,7L)).thenReturn(cliente);
        when(repository.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));
        var service = new ProjetoService(repository,clientes,empresas,usuario);
        var response = service.criar(new ProjetoRequest(2L,"Manual",BigDecimal.TEN,BigDecimal.ZERO,StatusProjeto.ATIVO,null));
        assertThat(response.status()).isEqualTo(StatusProjeto.PLANEJADO);
    }
}

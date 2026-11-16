package com.agencia.financeiro.projeto;

import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.cliente.model.Cliente;
import com.agencia.financeiro.cliente.service.ClienteService;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.empresa.service.EmpresaService;
import com.agencia.financeiro.orcamento.model.Orcamento;
import com.agencia.financeiro.orcamento.model.OrcamentoServico;
import com.agencia.financeiro.projeto.dao.ProjetoRepository;
import com.agencia.financeiro.projeto.model.Projeto;
import com.agencia.financeiro.projeto.model.ProjetoServico;
import com.agencia.financeiro.projeto.service.ProjetoService;
import com.agencia.financeiro.servico.model.Servico;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProjetoServiceFase2Test {

    @Test
    void naoPermiteRemoverUltimoServico() {
        var repository = mock(ProjetoRepository.class);
        var usuario = mock(UsuarioAutenticadoService.class);
        when(usuario.exigirEditor(anyString())).thenReturn(new UsuarioAutenticado(1L, 7L, "admin"));
        
        var empresa = new Empresa(); empresa.setId(7L);
        var cliente = new Cliente(); cliente.setId(2L); cliente.setEmpresa(empresa);
        var projeto = new Projeto(); projeto.setId(10L); projeto.setEmpresa(empresa); projeto.setCliente(cliente);
        
        var servico1 = new ProjetoServico();
        servico1.setId(1L);
        projeto.setServicos(new ArrayList<>(List.of(servico1)));
        
        when(repository.buscarParaAtualizacaoPorIdEEmpresaId(10L, 7L)).thenReturn(java.util.Optional.of(projeto));
        
        var service = new ProjetoService(repository, mock(ClienteService.class), mock(EmpresaService.class), usuario);
        
        assertThatThrownBy(() -> service.removerServico(10L, 1L))
            .isInstanceOf(ExcecaoApi.class)
            .hasMessageContaining("deve ter ao menos 1 servico");
    }

    @Test
    void recalculaReceitaPrevistaAoAlterarServicos() {
        var repository = mock(ProjetoRepository.class);
        var usuario = mock(UsuarioAutenticadoService.class);
        when(usuario.exigirEditor(anyString())).thenReturn(new UsuarioAutenticado(1L, 7L, "admin"));
        
        var empresa = new Empresa(); empresa.setId(7L);
        var cliente = new Cliente(); cliente.setId(2L); cliente.setEmpresa(empresa);
        var orcamento = new Orcamento();
        orcamento.setId(5L);
        
        var projeto = new Projeto();
        projeto.setId(10L);
        projeto.setEmpresa(empresa);
        projeto.setCliente(cliente);
        projeto.setOrcamento(orcamento);
        projeto.setValorNegociado(new BigDecimal("1000.00"));
        projeto.setReceitaPrevista(new BigDecimal("1000.00"));
        
        var servico = new Servico();
        servico.setId(1L);
        
        var ps1 = new ProjetoServico();
        ps1.setId(1L);
        ps1.setServico(servico);
        ps1.setQuantidade(new BigDecimal("5"));
        ps1.setValorUnitario(new BigDecimal("100.00"));
        
        var os1 = new OrcamentoServico();
        os1.setId(1L);
        os1.setQuantidade(new BigDecimal("5"));
        os1.setValorUnitario(new BigDecimal("100.00"));
        
        projeto.setServicos(new ArrayList<>(List.of(ps1)));
        orcamento.setServicos(new ArrayList<>(List.of(os1)));
        
        when(repository.buscarParaAtualizacaoPorIdEEmpresaId(10L, 7L)).thenReturn(java.util.Optional.of(projeto));
        when(repository.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));
        
        var service = new ProjetoService(repository, mock(ClienteService.class), mock(EmpresaService.class), usuario);
        
        // Snapshot original: 5 * 100 = 500
        // Nova quantidade: 10 * 100 = 1000
        // Receita prevista: 1000 + (1000 - 500) = 1500
        service.atualizarQuantidadeServico(10L, 1L, new BigDecimal("10"));
        
        assertThat(projeto.getReceitaPrevista()).isEqualByComparingTo(new BigDecimal("1500.00"));
    }
}

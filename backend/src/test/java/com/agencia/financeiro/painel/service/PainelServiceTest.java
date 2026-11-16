package com.agencia.financeiro.painel.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.receita.dao.ReceitaRepository;
import com.agencia.financeiro.despesa.dao.DespesaRepository;
import com.agencia.financeiro.painel.model.TotalDiario;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import org.junit.jupiter.api.Test;

class PainelServiceTest {
    final ReceitaRepository receitas = mock(ReceitaRepository.class);
    final DespesaRepository despesas = mock(DespesaRepository.class);
    final UsuarioAutenticadoService usuario = mock(UsuarioAutenticadoService.class);

    PainelService servico(String instante) {
        when(usuario.exigirUsuarioAtual()).thenReturn(new UsuarioAutenticado(1L, 11L, "viewer"));
        return new PainelService(receitas, despesas, usuario,
                Clock.fixed(Instant.parse(instante), ZoneId.of("America/Sao_Paulo")));
    }
    TotalDiario dia(String data, String valor) {
        return new TotalDiario() {
            public LocalDate getData() { return LocalDate.parse(data); }
            public BigDecimal getTotal() { return new BigDecimal(valor); }
        };
    }
    @Test void acumulaParcelasComCentavosPreencheDiasEUsaEmpresaDoPrincipal() {
        var servico = servico("2026-11-03T15:00:00Z");
        var inicio = LocalDate.of(2026, 11, 1);
        var fim = LocalDate.of(2026, 11, 4);
        when(receitas.agruparPorVencimento(11L, inicio, fim)).thenReturn(List.of(dia("2026-11-01", "33.34"), dia("2026-11-03", "66.66")));
        when(despesas.agruparPorVencimento(11L, inicio, fim)).thenReturn(List.of(dia("2026-11-02", "120.01")));
        var resumo = servico.obterResumo();
        assertEquals(new BigDecimal("100.00"), resumo.totalReceitas());
        assertEquals(new BigDecimal("120.01"), resumo.totalDespesas());
        assertEquals(new BigDecimal("-20.01"), resumo.lucroTotal());
        assertEquals(new BigDecimal("-20.01"), resumo.margemLucro());
        assertEquals(3, resumo.serieDiaria().size());
        assertEquals(new BigDecimal("33.34"), resumo.serieDiaria().get(1).receitas());
        assertEquals(resumo.totalReceitas(), resumo.serieDiaria().get(2).receitas());
        assertEquals(resumo.totalDespesas(), resumo.serieDiaria().get(2).despesas());
        verify(receitas).agruparPorVencimento(11L, inicio, fim);
        verify(despesas).agruparPorVencimento(11L, inicio, fim);
    }
    @Test void primeiroDiaSemDadosTemZerosEMargemIndisponivel() {
        var resumo = servico("2027-01-01T15:00:00Z").obterResumo();
        assertEquals(1, resumo.serieDiaria().size());
        assertEquals(LocalDate.of(2027, 1, 1), resumo.inicio());
        assertEquals(resumo.inicio(), resumo.fim());
        assertEquals(0, resumo.totalReceitas().signum());
        assertNull(resumo.margemLucro());
        assertTrue(resumo.receitasPorCliente().isEmpty());
        assertNull(resumo.comparacao());
    }
    @Test void fevereiroBissextoERelogioBrasileiroNaoIncluemDiaFuturo() {
        var resumo = servico("2024-03-01T01:30:00Z").obterResumo();
        assertEquals("2024-02", resumo.mes());
        assertEquals(29, resumo.serieDiaria().size());
        assertEquals(LocalDate.of(2024, 2, 29), resumo.fim());
        verify(receitas).agruparPorVencimento(11L, LocalDate.of(2024, 2, 1), LocalDate.of(2024, 3, 1));
    }
    @Test void preservaGrandesTotaisSemDouble() {
        var servico = servico("2026-11-01T15:00:00Z");
        when(receitas.agruparPorVencimento(anyLong(), any(), any())).thenReturn(List.of(dia("2026-11-01", "9007199254740993.17")));
        assertEquals(new BigDecimal("9007199254740993.17"), servico.obterResumo().totalReceitas());
    }
    @Test void rejeitaSemPrincipalAntesDeConsultarBanco() {
        when(usuario.exigirUsuarioAtual()).thenThrow(new IllegalStateException("sem principal"));
        var servico = new PainelService(receitas, despesas, usuario);
        assertThrows(IllegalStateException.class, servico::obterResumo);
        verifyNoInteractions(receitas, despesas);
    }
}

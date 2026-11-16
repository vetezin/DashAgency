package com.agencia.financeiro.compartilhado.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agencia.financeiro.compartilhado.service.CalculadoraParcelamento;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;

class CalculadoraParcelamentoTest {
    @Test
    void distribuiCentavosRestantesNasPrimeirasParcelas() {
        assertEquals(List.of(new BigDecimal("33.34"), new BigDecimal("33.33"), new BigDecimal("33.33")),
                CalculadoraParcelamento.dividirValor(new BigDecimal("100.00"), 3));
    }

    @Test
    void divideDezMilEmCincoParcelasIguais() {
        assertEquals(List.of(new BigDecimal("2000.00"), new BigDecimal("2000.00"),
                new BigDecimal("2000.00"), new BigDecimal("2000.00"), new BigDecimal("2000.00")),
                CalculadoraParcelamento.dividirValor(new BigDecimal("10000.00"), 5));
    }

    @Test
    void preservaTotalEParcelasPositivasParaTodasQuantidades() {
        BigDecimal total = new BigDecimal("9999999999.99");
        for (int quantidade = 1; quantidade <= 60; quantidade++) {
            List<BigDecimal> valoresParcelas = CalculadoraParcelamento.dividirValor(total, quantidade);
            assertEquals(total, valoresParcelas.stream().reduce(BigDecimal.ZERO, BigDecimal::add));
            assertEquals(quantidade, valoresParcelas.size());
            assertTrue(valoresParcelas.stream().allMatch(valor -> valor.signum() > 0 && valor.scale() == 2));
        }
    }

    @Test
    void calculaCadaVencimentoAPartirDaDataOriginal() {
        LocalDate dataInicial = LocalDate.of(2026, 1, 31);
        assertEquals(LocalDate.of(2026, 2, 28), CalculadoraParcelamento.adicionarMeses(dataInicial, 1));
        assertEquals(LocalDate.of(2026, 3, 31), CalculadoraParcelamento.adicionarMeses(dataInicial, 2));
        assertEquals(LocalDate.of(2024, 2, 29),
                CalculadoraParcelamento.adicionarMeses(LocalDate.of(2024, 1, 31), 1));
        assertEquals(LocalDate.of(2026, 11, 10),
                CalculadoraParcelamento.adicionarMeses(LocalDate.of(2026, 7, 10), 4));
    }

    @Test
    void rejeitaParcelasSemValorEValoresForaDaPrecisao() {
        assertThrows(ExcecaoApi.class,
                () -> CalculadoraParcelamento.dividirValor(new BigDecimal("0.01"), 2));
        assertThrows(ExcecaoApi.class,
                () -> CalculadoraParcelamento.dividirValor(new BigDecimal("10000000000.00"), 1));
        assertThrows(ExcecaoApi.class,
                () -> CalculadoraParcelamento.dividirValor(new BigDecimal("10.001"), 1));
        assertThrows(ExcecaoApi.class,
                () -> CalculadoraParcelamento.dividirValor(new BigDecimal("100.00"), 61));
    }
}

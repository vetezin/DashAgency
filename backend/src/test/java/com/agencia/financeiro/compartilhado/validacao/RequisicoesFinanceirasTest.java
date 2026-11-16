package com.agencia.financeiro.compartilhado.validacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.agencia.financeiro.despesa.dto.CadastroDespesaRequest;
import com.agencia.financeiro.receita.dto.CadastroReceitaRequest;
import com.agencia.financeiro.receita.dto.AtualizacaoReceitaRequest;
import com.agencia.financeiro.despesa.enums.StatusDespesa;
import com.agencia.financeiro.receita.enums.StatusReceita;

import jakarta.validation.Validation;

class RequisicoesFinanceirasTest {
    @Test
    void cadastroUsaPadroesERejeitaNulosExplicitos() {
        CadastroReceitaRequest requisicao = new CadastroReceitaRequest();
        requisicao.setProjetoId(1L);
        requisicao.setCategoriaId(2L);
        requisicao.setValorTotal(new BigDecimal("100.00"));
        requisicao.setDataVencimento(LocalDate.of(2026, 7, 10));
        requisicao.setDescricao("Consultoria");
        try (var fabrica = Validation.buildDefaultValidatorFactory()) {
            var validador = fabrica.getValidator();
            assertEquals(1, requisicao.getQuantidadeParcelas());
            assertEquals(StatusReceita.PENDENTE, requisicao.getStatus());
            assertTrue(validador.validate(requisicao).isEmpty());
            requisicao.setStatus(null);
            requisicao.setQuantidadeParcelas(null);
            assertEquals(2, validador.validate(requisicao).size());
        }
    }

    @Test
    void despesaUsaPadroesDaReceitaERejeitaDescricaoVazia() {
        CadastroDespesaRequest requisicao = new CadastroDespesaRequest();
        requisicao.setProjetoId(1L);
        requisicao.setCategoriaId(2L);
        requisicao.setValorTotal(new BigDecimal("100.00"));
        requisicao.setDataVencimento(LocalDate.of(2026, 7, 10));
        requisicao.setDescricao("  ");
        assertEquals(1, requisicao.getQuantidadeParcelas());
        assertEquals(StatusDespesa.PENDENTE, requisicao.getStatus());
        try (var fabrica = Validation.buildDefaultValidatorFactory()) {
            assertFalse(fabrica.getValidator().validate(requisicao).isEmpty());
        }
    }

    @Test
    void atualizacaoRejeitaValoresQueBancoArredondariaOuExcederia() {
        try (var fabrica = Validation.buildDefaultValidatorFactory()) {
            var validador = fabrica.getValidator();
            AtualizacaoReceitaRequest fracionado = new AtualizacaoReceitaRequest(1L, 2L,
                    new BigDecimal("100.001"), LocalDate.of(2026, 7, 10), StatusReceita.PENDENTE, "Servico");
            AtualizacaoReceitaRequest excedente = new AtualizacaoReceitaRequest(1L, 2L,
                    new BigDecimal("10000000000.00"), LocalDate.of(2026, 7, 10), StatusReceita.PENDENTE, "Servico");
            assertFalse(validador.validate(fracionado).isEmpty());
            assertFalse(validador.validate(excedente).isEmpty());
        }
    }
}

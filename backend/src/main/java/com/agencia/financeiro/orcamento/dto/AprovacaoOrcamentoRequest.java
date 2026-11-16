package com.agencia.financeiro.orcamento.dto;

import com.agencia.financeiro.compartilhado.validacao.ValidacaoCadastro;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record AprovacaoOrcamentoRequest(@NotBlank @Size(min = 2, max = 120) String nome,
        @Size(max = 2000) String descricao,
        @JsonProperty("valor_final") @NotNull @DecimalMin("0.01") @DecimalMax("9999999999.99")
        @Digits(integer = 10, fraction = 2) BigDecimal valorFinal) {
    public AprovacaoOrcamentoRequest {
        nome = ValidacaoCadastro.normalizarTextoObrigatorio(nome);
        descricao = ValidacaoCadastro.normalizarTextoOpcional(descricao);
    }
}

package com.agencia.financeiro.orcamento.dto;

import com.agencia.financeiro.compartilhado.validacao.ValidacaoCadastro;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
@Getter
@Setter
public class OrcamentoServicoRequest {
    @Positive
    private Long id;
    @NotNull @Positive
    private Long servicoId;
    @NotBlank @Size(min = 2, max = 200)
    private String descricao;
    @NotNull @DecimalMin(value = "0", inclusive = false) @DecimalMax("999999999.999") @Digits(integer = 9, fraction = 3)
    private BigDecimal quantidade;
    @NotNull @DecimalMin("0") @DecimalMax("9999999999.99") @Digits(integer = 10, fraction = 2)
    private BigDecimal valorUnitario;

    public void setDescricao(String descricao) {
        this.descricao = ValidacaoCadastro.normalizarTextoObrigatorio(descricao);
    }
}

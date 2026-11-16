package com.agencia.financeiro.projeto.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record AdicionarProjetoServicoRequest(
        @NotNull @Positive @JsonProperty("servico_id") Long servicoId,
        @NotNull @DecimalMin("0.001") @Digits(integer = 9, fraction = 3) BigDecimal quantidade) {}

package com.agencia.financeiro.projeto.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record QuantidadeProjetoServicoRequest(
        @NotNull @DecimalMin("0.001") @Digits(integer = 9, fraction = 3) BigDecimal quantidade) {}

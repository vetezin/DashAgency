package com.agencia.financeiro.despesa.dto;

import com.agencia.financeiro.despesa.enums.StatusDespesa;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import jakarta.validation.constraints.NotNull;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record AlteracaoStatusDespesaRequest(@NotNull @JsonProperty("status") StatusDespesa status) {
}

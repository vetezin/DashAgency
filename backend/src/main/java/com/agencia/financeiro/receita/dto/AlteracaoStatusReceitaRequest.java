package com.agencia.financeiro.receita.dto;

import com.agencia.financeiro.receita.enums.StatusReceita;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import jakarta.validation.constraints.NotNull;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record AlteracaoStatusReceitaRequest(@NotNull @JsonProperty("status") StatusReceita status) {
}

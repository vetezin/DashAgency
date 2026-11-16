package com.agencia.financeiro.orcamento.dto;

import com.agencia.financeiro.orcamento.enums.OrcamentoStatus;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import jakarta.validation.constraints.NotNull;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record AlteracaoStatusOrcamentoRequest(@NotNull @JsonProperty("status") OrcamentoStatus status) {
}
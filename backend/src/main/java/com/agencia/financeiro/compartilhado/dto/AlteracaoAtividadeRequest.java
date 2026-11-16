package com.agencia.financeiro.compartilhado.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import jakarta.validation.constraints.NotNull;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record AlteracaoAtividadeRequest(@NotNull @JsonProperty("ativo") @com.fasterxml.jackson.annotation.JsonAlias("is_active") Boolean ativo) {}

package com.agencia.financeiro.projeto.dto;

import com.agencia.financeiro.projeto.enums.StatusProjeto;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import jakarta.validation.constraints.NotNull;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record AlteracaoStatusProjetoRequest(@NotNull StatusProjeto status, String motivoCancelamento) {
    public AlteracaoStatusProjetoRequest(StatusProjeto status) { this(status, null); }
}

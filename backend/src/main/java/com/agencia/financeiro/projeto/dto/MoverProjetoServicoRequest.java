package com.agencia.financeiro.projeto.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;

public record MoverProjetoServicoRequest(@NotNull @Positive @JsonProperty("coluna_id") Long colunaId) {}

package com.agencia.financeiro.projeto.dto;

import jakarta.validation.constraints.NotNull;

public record MoverServicoRequest(
    @NotNull(message = "Coluna obrigatoria")
    Long colunaId
) {}

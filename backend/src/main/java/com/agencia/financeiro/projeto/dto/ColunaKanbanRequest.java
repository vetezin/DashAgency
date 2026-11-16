package com.agencia.financeiro.projeto.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ColunaKanbanRequest(
    @NotBlank(message = "Nome obrigatorio")
    @Size(max = 50, message = "Nome deve ter no maximo 50 caracteres")
    String nome
) {}

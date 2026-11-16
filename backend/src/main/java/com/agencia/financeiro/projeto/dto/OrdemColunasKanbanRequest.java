package com.agencia.financeiro.projeto.dto;

import jakarta.validation.constraints.*;
import java.util.List;

public record OrdemColunasKanbanRequest(@NotEmpty List<@NotNull @Positive Long> ids) {}

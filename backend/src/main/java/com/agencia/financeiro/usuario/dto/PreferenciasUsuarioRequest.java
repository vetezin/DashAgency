package com.agencia.financeiro.usuario.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;

public record PreferenciasUsuarioRequest(
        @JsonProperty("modo_escuro") @NotNull Boolean modoEscuro) {
}

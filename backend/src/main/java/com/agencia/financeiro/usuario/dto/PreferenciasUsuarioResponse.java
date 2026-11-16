package com.agencia.financeiro.usuario.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record PreferenciasUsuarioResponse(@JsonProperty("modo_escuro") boolean modoEscuro) {
}

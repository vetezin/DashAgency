package com.agencia.financeiro.autenticacao.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record AutenticacaoResponse(
        @JsonProperty("token_acesso") @com.fasterxml.jackson.annotation.JsonAlias("access_token") String tokenAcesso,
        @JsonProperty("tipo_token") @com.fasterxml.jackson.annotation.JsonAlias("token_type") String tipoToken,
        @JsonProperty("usuario") @com.fasterxml.jackson.annotation.JsonAlias("user") UsuarioAtualResponse usuario
) {}

package com.agencia.financeiro.autenticacao.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Locale;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record AutenticacaoRequest(
        @NotNull @Size(min = 3, max = 255) @JsonProperty("identificador") @com.fasterxml.jackson.annotation.JsonAlias("identifier") String identificador,
        @NotNull @Size(min = 1, max = 128) @JsonProperty("senha") @com.fasterxml.jackson.annotation.JsonAlias("password") String senha
) {
    public AutenticacaoRequest {
        if (identificador != null) identificador = identificador.strip().toLowerCase(Locale.ROOT);
    }

    @JsonCreator
    public static AutenticacaoRequest deJson(@JsonProperty("identificador") @com.fasterxml.jackson.annotation.JsonAlias("identifier") String identificador,
            @JsonProperty("email") String emailLegado, @JsonProperty("senha") @com.fasterxml.jackson.annotation.JsonAlias("password") String senha) {
        return new AutenticacaoRequest(identificador == null ? emailLegado : identificador, senha);
    }
}

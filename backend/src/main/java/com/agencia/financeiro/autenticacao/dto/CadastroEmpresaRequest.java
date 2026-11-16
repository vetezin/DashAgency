package com.agencia.financeiro.autenticacao.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import jakarta.validation.constraints.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record CadastroEmpresaRequest(
        @NotBlank @Size(min = 2, max = 120) @JsonProperty("nome_empresa") @com.fasterxml.jackson.annotation.JsonAlias("company_name") String nomeEmpresa,
        @NotBlank @Size(min = 2, max = 120) @JsonProperty("nome_responsavel") @com.fasterxml.jackson.annotation.JsonAlias("user_name") String nomeResponsavel,
        @NotNull @Size(min = 3, max = 30) @Pattern(regexp = "^[a-zA-Z0-9._-]+$") @JsonProperty("nome_usuario") @com.fasterxml.jackson.annotation.JsonAlias("username") String nomeUsuario,
        @NotBlank @Email @Size(max = 255) @JsonProperty("email") String email,
        @NotNull @Size(min = 8, max = 128) @JsonProperty("senha") @com.fasterxml.jackson.annotation.JsonAlias("password") String senha
) {
    public CadastroEmpresaRequest {
        if (nomeEmpresa != null) nomeEmpresa = nomeEmpresa.strip();
        if (nomeResponsavel != null) nomeResponsavel = nomeResponsavel.strip();
        if (nomeUsuario != null) nomeUsuario = nomeUsuario.toLowerCase(Locale.ROOT);
        if (email != null) email = email.strip().toLowerCase(Locale.ROOT);
    }

    @AssertTrue(message = "A senha nao pode ter mais de 72 bytes em bcrypt.")
    @com.fasterxml.jackson.annotation.JsonIgnore
    public boolean isSenhaDentroLimiteBcrypt() {
        return senha == null || senha.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}

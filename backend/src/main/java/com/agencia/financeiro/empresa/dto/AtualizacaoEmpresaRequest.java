package com.agencia.financeiro.empresa.dto;

import com.agencia.financeiro.compartilhado.validacao.ValidacaoCadastro;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import jakarta.validation.constraints.*;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record AtualizacaoEmpresaRequest(
        @NotBlank @Size(min = 2, max = 120) @JsonProperty("nome") @com.fasterxml.jackson.annotation.JsonAlias("name") String nome,
        @NotNull @JsonProperty("cnpj") String cnpj,
        @NotBlank @Email @Size(max = 255) @JsonProperty("email") String email,
        @NotNull @JsonProperty("telefone") @com.fasterxml.jackson.annotation.JsonAlias("phone") String telefone,
        @NotBlank @Size(min = 5, max = 255) @JsonProperty("endereco") @com.fasterxml.jackson.annotation.JsonAlias("address") String endereco,
        @Size(max = 255) @JsonProperty("site") @com.fasterxml.jackson.annotation.JsonAlias("website") String site,
        @NotNull @Pattern(regexp = "America/(Sao_Paulo|Recife|Fortaleza|Manaus|Cuiaba|Rio_Branco)") @JsonProperty("fuso_horario") @com.fasterxml.jackson.annotation.JsonAlias("timezone") String fusoHorario
) {
    public AtualizacaoEmpresaRequest {
        nome = ValidacaoCadastro.normalizarTextoObrigatorio(nome);
        cnpj = ValidacaoCadastro.normalizarCnpj(cnpj);
        telefone = ValidacaoCadastro.normalizarTelefone(telefone);
        endereco = ValidacaoCadastro.normalizarTextoObrigatorio(endereco);
        site = ValidacaoCadastro.normalizarTextoOpcional(site);
        if (site != null) {
            if (!site.startsWith("http://") && !site.startsWith("https://")) site = "https://" + site;
            if (!site.matches("(?i)^https?://[^.\\s]+\\.[^\\s]+$")) {
                throw new IllegalArgumentException("Website invalido.");
            }
        }
    }
}

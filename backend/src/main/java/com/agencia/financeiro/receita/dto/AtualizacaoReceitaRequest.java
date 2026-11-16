package com.agencia.financeiro.receita.dto;

import com.agencia.financeiro.receita.enums.StatusReceita;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record AtualizacaoReceitaRequest(
        @NotNull @JsonProperty("projeto_id") @com.fasterxml.jackson.annotation.JsonAlias("project_id") Long projetoId,
        @NotNull @JsonProperty("categoria_id") @com.fasterxml.jackson.annotation.JsonAlias("category_id") Long categoriaId,
        @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) @JsonProperty("valor") @com.fasterxml.jackson.annotation.JsonAlias("amount") BigDecimal valor,
        @NotNull @JsonProperty("data_vencimento") @com.fasterxml.jackson.annotation.JsonAlias("due_date") LocalDate dataVencimento,
        @NotNull @JsonProperty("status") StatusReceita status,
        @NotNull @Size(min = 2, max = 255) @JsonProperty("descricao") @com.fasterxml.jackson.annotation.JsonAlias("description") String descricao
) {

    @JsonProperty("orcamento_id")
    public void rejeitarOrcamento(Object valor) {
        throw new IllegalArgumentException("Vinculo com orcamento so pode ser definido na criacao.");
    }

    public AtualizacaoReceitaRequest {
        descricao = descricao == null ? null : descricao.strip();
    }
}

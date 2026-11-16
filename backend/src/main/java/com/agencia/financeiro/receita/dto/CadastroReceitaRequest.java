package com.agencia.financeiro.receita.dto;

import lombok.Getter;
import lombok.Setter;

import com.agencia.financeiro.receita.enums.StatusReceita;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
@Getter
@Setter
public class CadastroReceitaRequest {
    @NotNull
    @JsonProperty("projeto_id") @com.fasterxml.jackson.annotation.JsonAlias("project_id")
    private Long projetoId;
    @NotNull
    @JsonProperty("categoria_id") @com.fasterxml.jackson.annotation.JsonAlias("category_id")
    private Long categoriaId;
    @jakarta.validation.constraints.Positive
    @JsonProperty("orcamento_id")
    private Long orcamentoId;
    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 10, fraction = 2)
    @JsonProperty("valor_total") @com.fasterxml.jackson.annotation.JsonAlias("total_amount")
    private BigDecimal valorTotal;
    @NotNull
    @JsonProperty("data_vencimento") @com.fasterxml.jackson.annotation.JsonAlias("due_date")
    private LocalDate dataVencimento;
    @NotNull
    @Min(1)
    @Max(60)
    @JsonProperty("quantidade_parcelas") @com.fasterxml.jackson.annotation.JsonAlias("installment_count")
    private Integer quantidadeParcelas = 1;
    @NotNull
    @JsonProperty("status")
    private StatusReceita status = StatusReceita.PENDENTE;
    @NotNull
    @Size(min = 2, max = 255)
    @JsonProperty("descricao") @com.fasterxml.jackson.annotation.JsonAlias("description")
    private String descricao;

    public void setDescricao(String descricao) {
        this.descricao = descricao == null ? null : descricao.strip();
    }
}

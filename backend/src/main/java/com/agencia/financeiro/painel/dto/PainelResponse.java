package com.agencia.financeiro.painel.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record PainelResponse(
        @JsonProperty("mes") @com.fasterxml.jackson.annotation.JsonAlias("month") String mes,
        @Schema(type = "string", format = "decimal") @JsonProperty("total_receitas") @com.fasterxml.jackson.annotation.JsonAlias("revenue_total") BigDecimal totalReceitas,
        @Schema(type = "string", format = "decimal") @JsonProperty("total_despesas") @com.fasterxml.jackson.annotation.JsonAlias("expense_total") BigDecimal totalDespesas,
        @Schema(type = "string", format = "decimal") @JsonProperty("lucro_total") @com.fasterxml.jackson.annotation.JsonAlias("profit_total") BigDecimal lucroTotal,
        @Schema(type = "string", format = "decimal") @JsonProperty("margem_lucro") @com.fasterxml.jackson.annotation.JsonAlias("profit_margin") BigDecimal margemLucro,
        @JsonProperty("receitas_por_cliente") @com.fasterxml.jackson.annotation.JsonAlias("revenues_by_client") List<IndicadorCliente> receitasPorCliente,
        @JsonProperty("despesas_por_categoria") @com.fasterxml.jackson.annotation.JsonAlias("expenses_by_category") List<IndicadorCategoria> despesasPorCategoria,
        @JsonProperty("lucros_por_projeto") @com.fasterxml.jackson.annotation.JsonAlias("profits_by_project") List<IndicadorProjeto> lucrosPorProjeto,
        @JsonProperty("comparacao") @com.fasterxml.jackson.annotation.JsonAlias("comparison") ComparacaoMensal comparacao,
        @JsonProperty("inicio") java.time.LocalDate inicio,
        @JsonProperty("fim") java.time.LocalDate fim,
        @JsonProperty("serie_diaria") List<PontoDiario> serieDiaria
) {
    public record PontoDiario(java.time.LocalDate data, BigDecimal receitas, BigDecimal despesas) {}
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record IndicadorCliente(
            @JsonProperty("cliente_nome") @com.fasterxml.jackson.annotation.JsonAlias("client_name") String nomeCliente,
            @Schema(type = "string", format = "decimal") @JsonProperty("total_receitas") @com.fasterxml.jackson.annotation.JsonAlias("revenue_total") BigDecimal totalReceitas
    ) {}
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record IndicadorCategoria(
            @JsonProperty("categoria_nome") @com.fasterxml.jackson.annotation.JsonAlias("category_name") String nomeCategoria,
            @Schema(type = "string", format = "decimal") @JsonProperty("total_despesas") @com.fasterxml.jackson.annotation.JsonAlias("expense_total") BigDecimal totalDespesas
    ) {}
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record IndicadorProjeto(
            @JsonProperty("projeto_nome") @com.fasterxml.jackson.annotation.JsonAlias("project_name") String nomeProjeto,
            @Schema(type = "string", format = "decimal") @JsonProperty("lucro_total") @com.fasterxml.jackson.annotation.JsonAlias("profit_total") BigDecimal lucroTotal
    ) {}
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ComparacaoMensal(
            @JsonProperty("mes_atual") @com.fasterxml.jackson.annotation.JsonAlias("current_month") String mesAtual,
            @JsonProperty("mes_anterior") @com.fasterxml.jackson.annotation.JsonAlias("previous_month") String mesAnterior,
            @Schema(type = "string", format = "decimal") @JsonProperty("receita_atual") @com.fasterxml.jackson.annotation.JsonAlias("current_revenue") BigDecimal receitaAtual,
            @Schema(type = "string", format = "decimal") @JsonProperty("receita_anterior") @com.fasterxml.jackson.annotation.JsonAlias("previous_revenue") BigDecimal receitaAnterior
    ) {}
}

package com.agencia.financeiro.categoria.dto;

import com.agencia.financeiro.categoria.enums.TipoCategoria;
import com.agencia.financeiro.categoria.model.Categoria;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record CategoriaResponse(
        @JsonProperty("id") Long id,
        @JsonProperty("empresa_id") @com.fasterxml.jackson.annotation.JsonAlias("company_id") Long empresaId,
        @JsonProperty("nome") @com.fasterxml.jackson.annotation.JsonAlias("name") String nome,
        @JsonProperty("tipo") @com.fasterxml.jackson.annotation.JsonAlias("type") TipoCategoria tipo,
        @JsonProperty("ativo") @com.fasterxml.jackson.annotation.JsonAlias("is_active") boolean ativo,
        @JsonProperty("quantidade_lancamentos") @com.fasterxml.jackson.annotation.JsonAlias("transaction_count") long quantidadeLancamentos,
        @Schema(type = "string", format = "decimal") @JsonProperty("valor_total") @com.fasterxml.jackson.annotation.JsonAlias("total_amount") BigDecimal valorTotal,
        @JsonProperty("criado_em") @com.fasterxml.jackson.annotation.JsonAlias("created_at") OffsetDateTime criadoEm,
        @JsonProperty("atualizado_em") @com.fasterxml.jackson.annotation.JsonAlias("updated_at") OffsetDateTime atualizadoEm
) {
    public static CategoriaResponse deEntidade(Categoria categoria, long quantidadeLancamentos, @Schema(type = "string", format = "decimal") BigDecimal valorTotal) {
        return new CategoriaResponse(categoria.getId(), categoria.getEmpresa().getId(), categoria.getNome(),
                categoria.getTipo(), categoria.isAtivo(), quantidadeLancamentos, valorTotal,
                categoria.getCriadoEm(), categoria.getAtualizadoEm());
    }
}

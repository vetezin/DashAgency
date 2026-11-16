package com.agencia.financeiro.receita.dto;

import com.agencia.financeiro.receita.enums.StatusReceita;
import com.agencia.financeiro.receita.model.Receita;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record ReceitaResponse(
        @JsonProperty("id") Long id,
        @JsonProperty("empresa_id") @com.fasterxml.jackson.annotation.JsonAlias("company_id") Long empresaId,
        @JsonProperty("cliente_id") @com.fasterxml.jackson.annotation.JsonAlias("client_id") Long clienteId,
        @JsonProperty("cliente_nome") @com.fasterxml.jackson.annotation.JsonAlias("client_name") String nomeCliente,
        @JsonProperty("projeto_id") @com.fasterxml.jackson.annotation.JsonAlias("project_id") Long projetoId,
        @JsonProperty("projeto_nome") @com.fasterxml.jackson.annotation.JsonAlias("project_name") String nomeProjeto,
        @JsonProperty("categoria_id") @com.fasterxml.jackson.annotation.JsonAlias("category_id") Long categoriaId,
        @JsonProperty("categoria_nome") @com.fasterxml.jackson.annotation.JsonAlias("category_name") String nomeCategoria,
        @Schema(type = "string", format = "decimal") @JsonProperty("valor") @com.fasterxml.jackson.annotation.JsonAlias("amount") BigDecimal valor,
        @Schema(type = "string", format = "decimal") @JsonProperty("valor_total") @com.fasterxml.jackson.annotation.JsonAlias("total_amount") BigDecimal valorTotal,
        @JsonProperty("data_vencimento") @com.fasterxml.jackson.annotation.JsonAlias("due_date") LocalDate dataVencimento,
        @JsonProperty("status") StatusReceita status,
        @JsonProperty("descricao") @com.fasterxml.jackson.annotation.JsonAlias("description") String descricao,
        @JsonProperty("grupo_parcelamento_id") @com.fasterxml.jackson.annotation.JsonAlias("installment_group_id") UUID grupoParcelamentoId,
        @JsonProperty("numero_parcela") @com.fasterxml.jackson.annotation.JsonAlias("installment_number") int numeroParcela,
        @JsonProperty("quantidade_parcelas") @com.fasterxml.jackson.annotation.JsonAlias("installment_count") int quantidadeParcelas,
        @JsonProperty("criado_em") @com.fasterxml.jackson.annotation.JsonAlias("created_at") OffsetDateTime criadoEm,
        @JsonProperty("atualizado_em") @com.fasterxml.jackson.annotation.JsonAlias("updated_at") OffsetDateTime atualizadoEm,
        @JsonProperty("orcamento_id") Long orcamentoId
) {

    public static ReceitaResponse deEntidade(Receita entidade) {
        return new ReceitaResponse(
                entidade.getId(), entidade.getEmpresa().getId(),
                entidade.getCliente().getId(), entidade.getCliente().getNome(),
                entidade.getProjeto().getId(), entidade.getProjeto().getNome(),
                entidade.getCategoria().getId(), entidade.getCategoria().getNome(),
                entidade.getValor(), entidade.getValorTotal(), entidade.getDataVencimento(),
                entidade.getStatus(), entidade.getDescricao(), entidade.getGrupoParcelamentoId(),
                entidade.getNumeroParcela(), entidade.getQuantidadeParcelas(),
                entidade.getCriadoEm(), entidade.getAtualizadoEm(),
                entidade.getOrcamento() == null ? null : entidade.getOrcamento().getId());
    }
}

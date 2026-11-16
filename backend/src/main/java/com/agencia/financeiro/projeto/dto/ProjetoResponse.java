package com.agencia.financeiro.projeto.dto;

import com.agencia.financeiro.projeto.enums.StatusProjeto;
import com.agencia.financeiro.projeto.model.Projeto;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record ProjetoResponse(
        @JsonProperty("id") Long id,
        @JsonProperty("empresa_id") @com.fasterxml.jackson.annotation.JsonAlias("company_id") Long empresaId,
        @JsonProperty("cliente_id") @com.fasterxml.jackson.annotation.JsonAlias("client_id") Long clienteId,
        @JsonProperty("cliente_nome") @com.fasterxml.jackson.annotation.JsonAlias("client_name") String nomeCliente,
        @JsonProperty("cliente_nome_empresa") @com.fasterxml.jackson.annotation.JsonAlias("client_company_name") String nomeEmpresaCliente,
        @JsonProperty("nome") @com.fasterxml.jackson.annotation.JsonAlias("name") String nome,
        @Schema(type = "string", format = "decimal") @JsonProperty("receita_prevista") @com.fasterxml.jackson.annotation.JsonAlias("expected_revenue") BigDecimal receitaPrevista,
        @Schema(type = "string", format = "decimal") @JsonProperty("custo_previsto") @com.fasterxml.jackson.annotation.JsonAlias("expected_cost") BigDecimal custoPrevisto,
        @JsonProperty("status") StatusProjeto status,
        @JsonProperty("descricao") @com.fasterxml.jackson.annotation.JsonAlias("description") String descricao,
        @JsonProperty("criado_em") @com.fasterxml.jackson.annotation.JsonAlias("created_at") OffsetDateTime criadoEm,
        @JsonProperty("atualizado_em") @com.fasterxml.jackson.annotation.JsonAlias("updated_at") OffsetDateTime atualizadoEm,
        Long orcamentoId, String motivoCancelamento
) {
    public static ProjetoResponse deEntidade(Projeto projeto) {
        return new ProjetoResponse(projeto.getId(), projeto.getEmpresa().getId(),
                projeto.getCliente().getId(), projeto.getCliente().getNome(),
                projeto.getCliente().getNomeEmpresa(), projeto.getNome(), projeto.getReceitaPrevista(),
                projeto.getCustoPrevisto(), projeto.getStatus(), projeto.getDescricao(),
                projeto.getCriadoEm(), projeto.getAtualizadoEm(),
                projeto.getOrcamento() == null ? null : projeto.getOrcamento().getId(), projeto.getMotivoCancelamento());
    }
}

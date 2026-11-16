package com.agencia.financeiro.cliente.dto;

import com.agencia.financeiro.cliente.model.Cliente;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.time.OffsetDateTime;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record ClienteResponse(
        @JsonProperty("id") Long id,
        @JsonProperty("empresa_id") @com.fasterxml.jackson.annotation.JsonAlias("company_id") Long empresaId,
        @JsonProperty("nome") @com.fasterxml.jackson.annotation.JsonAlias("name") String nome,
        @JsonProperty("nome_empresa") @com.fasterxml.jackson.annotation.JsonAlias("company_name") String nomeEmpresa,
        @JsonProperty("documento") @com.fasterxml.jackson.annotation.JsonAlias("document") String documento,
        @JsonProperty("email") String email,
        @JsonProperty("telefone") @com.fasterxml.jackson.annotation.JsonAlias("phone") String telefone,
        @JsonProperty("endereco") @com.fasterxml.jackson.annotation.JsonAlias("address") String endereco,
        @JsonProperty("observacoes") @com.fasterxml.jackson.annotation.JsonAlias("notes") String observacoes,
        @JsonProperty("ativo") @com.fasterxml.jackson.annotation.JsonAlias("is_active") boolean ativo,
        @JsonProperty("criado_em") @com.fasterxml.jackson.annotation.JsonAlias("created_at") OffsetDateTime criadoEm,
        @JsonProperty("atualizado_em") @com.fasterxml.jackson.annotation.JsonAlias("updated_at") OffsetDateTime atualizadoEm
) {
    public static ClienteResponse deEntidade(Cliente cliente) {
        return new ClienteResponse(cliente.getId(), cliente.getEmpresa().getId(), cliente.getNome(),
                cliente.getNomeEmpresa(), cliente.getDocumento(), cliente.getEmail(), cliente.getTelefone(),
                cliente.getEndereco(), cliente.getObservacoes(), cliente.isAtivo(), cliente.getCriadoEm(),
                cliente.getAtualizadoEm());
    }
}

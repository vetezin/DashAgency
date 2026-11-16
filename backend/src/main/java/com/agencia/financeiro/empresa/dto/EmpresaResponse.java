package com.agencia.financeiro.empresa.dto;

import com.agencia.financeiro.empresa.model.Empresa;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.time.OffsetDateTime;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record EmpresaResponse(
        @JsonProperty("id") Long id,
        @JsonProperty("criado_em") @com.fasterxml.jackson.annotation.JsonAlias("created_at") OffsetDateTime criadoEm,
        @JsonProperty("atualizado_em") @com.fasterxml.jackson.annotation.JsonAlias("updated_at") OffsetDateTime atualizadoEm,
        @JsonProperty("nome") @com.fasterxml.jackson.annotation.JsonAlias("name") String nome,
        @JsonProperty("status") String status,
        @JsonProperty("cnpj") String cnpj,
        @JsonProperty("email") String email,
        @JsonProperty("telefone") @com.fasterxml.jackson.annotation.JsonAlias("phone") String telefone,
        @JsonProperty("endereco") @com.fasterxml.jackson.annotation.JsonAlias("address") String endereco,
        @JsonProperty("site") @com.fasterxml.jackson.annotation.JsonAlias("website") String site,
        @JsonProperty("fuso_horario") @com.fasterxml.jackson.annotation.JsonAlias("timezone") String fusoHorario
) {
    public static EmpresaResponse deEntidade(Empresa empresa) {
        return new EmpresaResponse(empresa.getId(), empresa.getCriadoEm(), empresa.getAtualizadoEm(),
            empresa.getNome(), empresa.getStatus().getValorExterno(), empresa.getCnpj(), empresa.getEmail(),
            empresa.getTelefone(), empresa.getEndereco(), empresa.getSite(), empresa.getFusoHorario());
    }
}

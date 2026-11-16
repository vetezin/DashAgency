package com.agencia.financeiro.autenticacao.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record CadastroEmpresaResponse(
        @JsonProperty("empresa_id") @com.fasterxml.jackson.annotation.JsonAlias("company_id") Long empresaId,
        @JsonProperty("usuario_id") @com.fasterxml.jackson.annotation.JsonAlias("user_id") Long usuarioId,
        @JsonProperty("assinatura_id") @com.fasterxml.jackson.annotation.JsonAlias("subscription_id") Long assinaturaId,
        @JsonProperty("status") String status,
        @JsonProperty("mensagem") @com.fasterxml.jackson.annotation.JsonAlias("message") String mensagem
) {}

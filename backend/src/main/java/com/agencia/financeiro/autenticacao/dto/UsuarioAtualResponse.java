package com.agencia.financeiro.autenticacao.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.time.OffsetDateTime;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record UsuarioAtualResponse(
        @JsonProperty("id") Long id,
        @JsonProperty("nome") @com.fasterxml.jackson.annotation.JsonAlias("name") String nome,
        @JsonProperty("nome_usuario") @com.fasterxml.jackson.annotation.JsonAlias("username") String nomeUsuario,
        @JsonProperty("email") String email,
        @JsonProperty("ativo") @com.fasterxml.jackson.annotation.JsonAlias("is_active") boolean ativo,
        @JsonProperty("perfil") @com.fasterxml.jackson.annotation.JsonAlias("role") String perfil,
        @JsonProperty("empresa") @com.fasterxml.jackson.annotation.JsonAlias("company") ContextoEmpresa empresa,
        @JsonProperty("assinatura") @com.fasterxml.jackson.annotation.JsonAlias("subscription") ContextoAssinatura assinatura,
        @JsonProperty("permissoes_plataforma") java.util.List<String> permissoesPlataforma
) {
    public UsuarioAtualResponse {
        permissoesPlataforma = permissoesPlataforma == null ? java.util.List.of() : java.util.List.copyOf(permissoesPlataforma);
    }

    public UsuarioAtualResponse(Long id, String nome, String nomeUsuario, String email, boolean ativo,
            String perfil, ContextoEmpresa empresa, ContextoAssinatura assinatura) {
        this(id, nome, nomeUsuario, email, ativo, perfil, empresa, assinatura, java.util.List.of());
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ContextoEmpresa(
            @JsonProperty("id") Long id,
            @JsonProperty("nome") @com.fasterxml.jackson.annotation.JsonAlias("name") String nome,
            @JsonProperty("status") String status
    ) {}
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ContextoAssinatura(
            @JsonProperty("id") Long id,
            @JsonProperty("status") String status,
            @JsonProperty("plano_id") @com.fasterxml.jackson.annotation.JsonAlias("plan_id") Long planoId,
            @JsonProperty("codigo_plano") @com.fasterxml.jackson.annotation.JsonAlias("plan_code") String codigoPlano,
            @JsonProperty("nome_plano") @com.fasterxml.jackson.annotation.JsonAlias("plan_name") String nomePlano,
            @JsonProperty("expira_em") @com.fasterxml.jackson.annotation.JsonAlias("expires_at") OffsetDateTime expiraEm,
            @JsonProperty("acesso_ativo") @com.fasterxml.jackson.annotation.JsonAlias("access_active") boolean acessoAtivo
    ) {}
}

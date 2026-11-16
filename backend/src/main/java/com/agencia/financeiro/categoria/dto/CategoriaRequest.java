package com.agencia.financeiro.categoria.dto;

import lombok.Getter;
import lombok.Setter;

import com.agencia.financeiro.categoria.enums.TipoCategoria;
import com.agencia.financeiro.compartilhado.validacao.ValidacaoCadastro;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
@Getter
public class CategoriaRequest {
    @NotBlank @Size(min = 2, max = 80)
    @JsonProperty("nome") @com.fasterxml.jackson.annotation.JsonAlias("name")
    private String nome;
    @NotNull
    @JsonProperty("tipo") @com.fasterxml.jackson.annotation.JsonAlias("type")
    @Setter
    private TipoCategoria tipo;
    @NotNull
    @JsonProperty("ativo") @com.fasterxml.jackson.annotation.JsonAlias("is_active")
    private Boolean ativo = true;

    public CategoriaRequest() {}

    public CategoriaRequest(String nome, TipoCategoria tipo, Boolean ativo) {
        setNome(nome);
        setTipo(tipo);
        setAtivo(ativo == null ? true : ativo);
    }

    public void setNome(String nome) { this.nome = ValidacaoCadastro.normalizarTextoObrigatorio(nome); }
    @JsonSetter(nulls = Nulls.FAIL)
    public void setAtivo(Boolean ativo) { this.ativo = ativo; }
}

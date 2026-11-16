package com.agencia.financeiro.servico.dto;

import com.agencia.financeiro.compartilhado.validacao.ValidacaoCadastro;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
@Getter
public class ServicoRequest {
    @NotBlank @Size(min = 2, max = 150)
    private String nome;
    private String descricao;
    @NotNull @DecimalMin("0") @DecimalMax("9999999999.99") @Digits(integer = 10, fraction = 2)
    @Setter
    private BigDecimal precoBase;
    @NotNull
    private Boolean ativo = true;

    public ServicoRequest() {}

    public ServicoRequest(String nome, String descricao, BigDecimal precoBase, Boolean ativo) {
        setNome(nome);
        setDescricao(descricao);
        setPrecoBase(precoBase);
        setAtivo(ativo == null ? true : ativo);
    }

    public void setNome(String nome) { this.nome = ValidacaoCadastro.normalizarTextoObrigatorio(nome); }
    public void setDescricao(String descricao) { this.descricao = ValidacaoCadastro.normalizarTextoOpcional(descricao); }
    @JsonSetter(nulls = Nulls.FAIL)
    public void setAtivo(Boolean ativo) { this.ativo = ativo; }
}

package com.agencia.financeiro.cliente.dto;

import lombok.Getter;

import com.agencia.financeiro.compartilhado.validacao.ValidacaoCadastro;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
@Getter
public class ClienteRequest {
    @NotBlank @Size(min = 2, max = 120)
    @JsonProperty("nome") @com.fasterxml.jackson.annotation.JsonAlias("name")
    private String nome;
    @NotBlank @Size(min = 2, max = 120)
    @JsonProperty("nome_empresa") @com.fasterxml.jackson.annotation.JsonAlias("company_name")
    private String nomeEmpresa;
    @NotNull
    @JsonProperty("documento") @com.fasterxml.jackson.annotation.JsonAlias("document")
    private String documento;
    @NotBlank @Email @Size(max = 255)
    @JsonProperty("email")
    private String email;
    @NotNull
    @JsonProperty("telefone") @com.fasterxml.jackson.annotation.JsonAlias("phone")
    private String telefone;
    @Size(max = 255)
    @JsonProperty("endereco") @com.fasterxml.jackson.annotation.JsonAlias("address")
    private String endereco;
    @Size(max = 2000)
    @JsonProperty("observacoes") @com.fasterxml.jackson.annotation.JsonAlias("notes")
    private String observacoes;
    @NotNull
    @JsonProperty("ativo") @com.fasterxml.jackson.annotation.JsonAlias("is_active")
    private Boolean ativo = true;

    public ClienteRequest() {}

    public ClienteRequest(String nome, String nomeEmpresa, String documento, String email, String telefone,
                         String endereco, String observacoes, Boolean ativo) {
        setNome(nome);
        setNomeEmpresa(nomeEmpresa);
        setDocumento(documento);
        setEmail(email);
        setTelefone(telefone);
        setEndereco(endereco);
        setObservacoes(observacoes);
        setAtivo(ativo == null ? true : ativo);
    }

    public void setNome(String nome) { this.nome = ValidacaoCadastro.normalizarTextoObrigatorio(nome); }
    public void setNomeEmpresa(String nomeEmpresa) { this.nomeEmpresa = ValidacaoCadastro.normalizarTextoObrigatorio(nomeEmpresa); }
    public void setDocumento(String documento) { this.documento = ValidacaoCadastro.normalizarDocumento(documento); }
    public void setEmail(String email) { this.email = ValidacaoCadastro.normalizarEmail(email); }
    public void setTelefone(String telefone) { this.telefone = ValidacaoCadastro.normalizarTelefone(telefone); }
    public void setEndereco(String endereco) { this.endereco = ValidacaoCadastro.normalizarTextoOpcional(endereco); }
    public void setObservacoes(String observacoes) { this.observacoes = ValidacaoCadastro.normalizarTextoOpcional(observacoes); }
    @JsonSetter(nulls = Nulls.FAIL)
    public void setAtivo(Boolean ativo) { this.ativo = ativo; }
}

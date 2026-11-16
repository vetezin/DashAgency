package com.agencia.financeiro.projeto.dto;

import lombok.Getter;
import lombok.Setter;

import com.agencia.financeiro.compartilhado.validacao.ValidacaoCadastro;
import com.agencia.financeiro.projeto.enums.StatusProjeto;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
@Getter
public class ProjetoRequest {
    @NotNull
    @JsonProperty("cliente_id") @com.fasterxml.jackson.annotation.JsonAlias("client_id")
    @Setter
    private Long clienteId;
    @NotBlank @Size(min = 2, max = 120)
    @JsonProperty("nome") @com.fasterxml.jackson.annotation.JsonAlias("name")
    private String nome;
    @NotNull @DecimalMin("0") @Digits(integer = 10, fraction = 2)
    @JsonProperty("receita_prevista") @com.fasterxml.jackson.annotation.JsonAlias("expected_revenue")
    private BigDecimal receitaPrevista = BigDecimal.ZERO;
    @NotNull @DecimalMin("0") @Digits(integer = 10, fraction = 2)
    @JsonProperty("custo_previsto") @com.fasterxml.jackson.annotation.JsonAlias("expected_cost")
    private BigDecimal custoPrevisto = BigDecimal.ZERO;
    @NotNull
    @JsonProperty("status")
    private StatusProjeto status = StatusProjeto.PLANEJADO;
    @Size(max = 2000)
    @JsonProperty("descricao") @com.fasterxml.jackson.annotation.JsonAlias("description")
    private String descricao;

    @Setter
    private String motivoCancelamento;

    public ProjetoRequest() {}

    public ProjetoRequest(Long clienteId, String nome, BigDecimal receitaPrevista,
                          BigDecimal custoPrevisto, StatusProjeto status, String descricao) {
        setClienteId(clienteId);
        setNome(nome);
        setReceitaPrevista(receitaPrevista == null ? BigDecimal.ZERO : receitaPrevista);
        setCustoPrevisto(custoPrevisto == null ? BigDecimal.ZERO : custoPrevisto);
        setStatus(status == null ? StatusProjeto.PLANEJADO : status);
        setDescricao(descricao);
    }

    public void setNome(String nome) { this.nome = ValidacaoCadastro.normalizarTextoObrigatorio(nome); }
    @JsonSetter(nulls = Nulls.FAIL)
    public void setReceitaPrevista(BigDecimal receitaPrevista) { this.receitaPrevista = receitaPrevista; }
    @JsonSetter(nulls = Nulls.FAIL)
    public void setCustoPrevisto(BigDecimal custoPrevisto) { this.custoPrevisto = custoPrevisto; }
    @JsonSetter(nulls = Nulls.FAIL)
    public void setStatus(StatusProjeto status) { this.status = status; }
    public void setDescricao(String descricao) { this.descricao = ValidacaoCadastro.normalizarTextoOpcional(descricao); }
}

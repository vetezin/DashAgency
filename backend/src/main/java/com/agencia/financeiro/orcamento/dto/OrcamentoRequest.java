package com.agencia.financeiro.orcamento.dto;

import com.agencia.financeiro.compartilhado.validacao.ValidacaoCadastro;
import com.agencia.financeiro.orcamento.enums.OrcamentoStatus;
import com.fasterxml.jackson.annotation.*;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
@Getter
public class OrcamentoRequest {
    @NotNull @Positive @Setter
    private Long clienteId;
    @NotBlank @Size(min = 2, max = 200)
    private String descricao;
    @DecimalMin("0.01") @DecimalMax("9999999999.99") @Digits(integer = 10, fraction = 2) @Setter
    private BigDecimal valorFinal;
    @NotNull
    private OrcamentoStatus status = OrcamentoStatus.PENDENTE;
    @JsonIgnore
    private boolean statusInformado;
    @NotNull @Setter
    private LocalDate dataEmissao;
    private Long empresaId;
    @JsonIgnore
    private boolean empresaInformada;
    @Valid
    private List<@NotNull OrcamentoServicoRequest> servicos;
    @JsonIgnore
    private boolean servicosInformados;

    public OrcamentoRequest() {}
    public OrcamentoRequest(String descricao, BigDecimal valorFinal, OrcamentoStatus status) {
        setDescricao(descricao); setValorFinal(valorFinal); setStatus(status);
    }
    public void setDescricao(String descricao) { this.descricao = ValidacaoCadastro.normalizarTextoObrigatorio(descricao); }
    @JsonSetter(nulls = Nulls.FAIL)
    public void setStatus(OrcamentoStatus status) { this.status = status; this.statusInformado = true; }
    @JsonSetter("empresa_id")
    public void setEmpresaId(Long empresaId) { this.empresaId = empresaId; this.empresaInformada = true; }
    @JsonSetter(value = "servicos", nulls = Nulls.FAIL)
    public void setServicos(List<OrcamentoServicoRequest> servicos) { this.servicos = servicos; this.servicosInformados = true; }
}

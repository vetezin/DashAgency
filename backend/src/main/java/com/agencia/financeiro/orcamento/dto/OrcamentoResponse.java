package com.agencia.financeiro.orcamento.dto;

import com.agencia.financeiro.orcamento.model.Orcamento;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record OrcamentoResponse(Long id, Long empresaId, Long clienteId, Long projetoId, String descricao,
        BigDecimal valorSugerido, BigDecimal valorFinal, String status, LocalDate dataEmissao,
        OffsetDateTime criadoEm, OffsetDateTime atualizadoEm,
        @JsonInclude(JsonInclude.Include.NON_NULL) List<OrcamentoServicoResponse> servicos) {
    public static OrcamentoResponse deEntidade(Orcamento orcamento) { return deEntidade(orcamento, true); }
    public static OrcamentoResponse deEntidade(Orcamento o, boolean detalhe) {
        return new OrcamentoResponse(o.getId(), o.getEmpresa().getId(), o.getCliente().getId(),
                o.getProjeto() == null ? null : o.getProjeto().getId(), o.getDescricao(), o.getValorSugerido(),
                o.getValorFinal(), o.getStatus().getValorExterno(), o.getDataEmissao(), o.getCriadoEm(),
                o.getAtualizadoEm(), detalhe ? o.getServicos().stream().map(OrcamentoServicoResponse::deEntidade).toList() : null);
    }
}

package com.agencia.financeiro.orcamento.dto;

import com.agencia.financeiro.orcamento.model.OrcamentoServico;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.math.BigDecimal;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record OrcamentoServicoResponse(Long id, Long servicoId, String descricao, BigDecimal quantidade,
        BigDecimal valorUnitario, int ordem, BigDecimal subtotal) {
    public static OrcamentoServicoResponse deEntidade(OrcamentoServico item) {
        return new OrcamentoServicoResponse(item.getId(), item.getServico().getId(), item.getDescricao(),
                item.getQuantidade(), item.getValorUnitario(), item.getOrdem(), item.getSubtotal());
    }
}

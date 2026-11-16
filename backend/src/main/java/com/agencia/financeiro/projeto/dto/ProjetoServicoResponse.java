package com.agencia.financeiro.projeto.dto;

import com.agencia.financeiro.projeto.model.ProjetoServico;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;

public record ProjetoServicoResponse(Long id, @JsonProperty("servico_id") Long servicoId,
        String descricao, BigDecimal quantidade, @JsonProperty("valor_unitario") BigDecimal valorUnitario,
        BigDecimal subtotal, @JsonProperty("coluna_id") Long colunaId,
        @JsonProperty("ordem_na_coluna") Integer ordemNaColuna) {
    public static ProjetoServicoResponse deEntidade(ProjetoServico item) {
        return new ProjetoServicoResponse(item.getId(), item.getServico().getId(), item.getDescricao(),
                item.getQuantidade(), item.getValorUnitario(), item.getSubtotal(),
                item.getColuna() == null ? null : item.getColuna().getId(), item.getOrdemNaColuna());
    }
}

package com.agencia.financeiro.servico.dto;

import com.agencia.financeiro.servico.model.Servico;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record ServicoResponse(Long id, Long empresaId, String nome, String descricao,
        @Schema(type = "string", format = "decimal") BigDecimal precoBase, boolean ativo,
        OffsetDateTime criadoEm, OffsetDateTime atualizadoEm) {
    public static ServicoResponse deEntidade(Servico servico) {
        return new ServicoResponse(servico.getId(), servico.getEmpresa().getId(), servico.getNome(),
                servico.getDescricao(), servico.getPrecoBase(), servico.isAtivo(),
                servico.getCriadoEm(), servico.getAtualizadoEm());
    }
}

package com.agencia.financeiro.administracao.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.time.OffsetDateTime;

/** Projecao minima da assinatura: sem dado financeiro. auditoria_id presente apenas em comandos. */
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record AssinaturaAdministrativaResponse(Long id, Long empresaId, String empresaNome, String empresaStatus,
        Long planoId, String planoCodigo, String status, OffsetDateTime iniciaEm, OffsetDateTime expiraEm,
        boolean acessoPermitido, Long versao, Long auditoriaId) {
}

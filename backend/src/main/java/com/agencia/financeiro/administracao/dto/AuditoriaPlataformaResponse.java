package com.agencia.financeiro.administracao.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.time.OffsetDateTime;
import java.util.Map;

/** Evento de auditoria em leitura; antes/depois seguem a allowlist gravada no registro. */
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record AuditoriaPlataformaResponse(Long id, Long atorUsuarioId, String atorOperacional, Long empresaId,
        Long assinaturaId, Long usuarioAlvoId, String acao, String motivo, OffsetDateTime ocorridoEm, Map<String, Object> antes,
        Map<String, Object> depois, Long versaoAnterior, Long versaoPosterior) {
}

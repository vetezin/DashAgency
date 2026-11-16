package com.agencia.financeiro.administracao.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

/** Corpo dos comandos de assinatura sem campos de validade. Validacao no servico administrativo. */
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record AcaoAssinaturaRequest(String motivo, Long versao) {
}

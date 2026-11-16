package com.agencia.financeiro.administracao.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.time.OffsetDateTime;

/**
 * Corpo dos comandos com validade. Expiracao e explicita e obrigatoria: nao existe sem_validade
 * nesta politica. Validacao no servico administrativo.
 */
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record ValidadeAssinaturaRequest(String motivo, Long versao, OffsetDateTime expiraEm) {
}

package com.agencia.financeiro.administracao.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

/** Projecao minima da empresa: identificacao, situacao e assinatura vigente; sem contato ou financas. */
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record EmpresaAdministrativaResponse(Long id, String nome, String status,
        AssinaturaAdministrativaResponse assinatura) {
}

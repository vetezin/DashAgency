package com.agencia.financeiro.compartilhado.exception;

import org.springframework.http.HttpStatus;

public class OrcamentoImutavelException extends ValidacaoNegocioException {
    public OrcamentoImutavelException(String mensagem) {
        super(HttpStatus.CONFLICT, mensagem);
    }

    public OrcamentoImutavelException() {
        super(HttpStatus.CONFLICT, "Orcamento aprovado e imutavel.");
    }
}

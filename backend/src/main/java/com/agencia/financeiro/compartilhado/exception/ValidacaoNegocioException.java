package com.agencia.financeiro.compartilhado.exception;

import org.springframework.http.HttpStatus;

public class ValidacaoNegocioException extends ExcecaoApi {
    public ValidacaoNegocioException(HttpStatus status, String mensagem) {
        super(status, mensagem);
    }

    public ValidacaoNegocioException(String mensagem) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, mensagem);
    }
}

package com.agencia.financeiro.compartilhado.exception;

import org.springframework.http.HttpStatus;

public class EntidadeNaoEncontradaException extends ExcecaoApi {
    public EntidadeNaoEncontradaException(String mensagem) {
        super(HttpStatus.NOT_FOUND, mensagem);
    }
}

package com.agencia.financeiro.compartilhado.exception;

import org.springframework.http.HttpStatus;

public class ExcecaoApi extends RuntimeException {
    private final HttpStatus status;
    private final String codigo;

    public ExcecaoApi(HttpStatus status, String mensagem) {
        this(status, mensagem, null);
    }

    public ExcecaoApi(HttpStatus status, String mensagem, String codigo) {
        super(mensagem);
        this.status = status;
        this.codigo = codigo;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCodigo() {
        return codigo;
    }
}

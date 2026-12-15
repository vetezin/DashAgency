package com.agencia.financeiro.compartilhado.exception;

public class ProjetoNaoEncontradoException extends EntidadeNaoEncontradaException {
    public ProjetoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }

    public ProjetoNaoEncontradoException() {
        super("Projeto nao encontrado.");
    }
}

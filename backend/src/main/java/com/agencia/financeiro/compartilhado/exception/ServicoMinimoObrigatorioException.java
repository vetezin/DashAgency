package com.agencia.financeiro.compartilhado.exception;

public class ServicoMinimoObrigatorioException extends ValidacaoNegocioException {
    public ServicoMinimoObrigatorioException(String mensagem) {
        super(mensagem);
    }

    public ServicoMinimoObrigatorioException() {
        super("Projeto deve ter ao menos 1 servico.");
    }
}

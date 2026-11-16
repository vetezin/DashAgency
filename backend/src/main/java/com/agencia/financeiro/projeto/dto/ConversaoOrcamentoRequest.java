package com.agencia.financeiro.projeto.dto;

import com.agencia.financeiro.compartilhado.validacao.ValidacaoCadastro;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ConversaoOrcamentoRequest(@NotBlank @Size(min = 2, max = 120) String nome,
        @Size(max = 2000) String descricao) {
    public ConversaoOrcamentoRequest {
        nome = ValidacaoCadastro.normalizarTextoObrigatorio(nome);
        descricao = ValidacaoCadastro.normalizarTextoOpcional(descricao);
    }
}

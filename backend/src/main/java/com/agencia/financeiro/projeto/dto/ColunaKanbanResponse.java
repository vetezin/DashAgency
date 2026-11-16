package com.agencia.financeiro.projeto.dto;

public record ColunaKanbanResponse(
    Long id,
    String nome,
    Integer ordem,
    Boolean essencial
) {
    public static ColunaKanbanResponse deEntidade(com.agencia.financeiro.projeto.model.ColunaKanban coluna) {
        return new ColunaKanbanResponse(
            coluna.getId(),
            coluna.getNome(),
            coluna.getOrdem(),
            coluna.getEssencial()
        );
    }
}

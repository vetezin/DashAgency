package com.agencia.financeiro.projeto.dao;

import com.agencia.financeiro.projeto.model.ColunaKanban;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ColunaKanbanRepository extends JpaRepository<ColunaKanban, Long> {
    List<ColunaKanban> findByEmpresaIdOrderByOrdem(Long empresaId);
    
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("UPDATE ProjetoServico ps SET ps.coluna.id = :novaColunaId WHERE ps.coluna.id = :antigaColunaId")
    void moverServicosParaColuna(Long antigaColunaId, Long novaColunaId);
}

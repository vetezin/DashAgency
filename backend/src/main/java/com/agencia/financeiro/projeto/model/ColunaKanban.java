package com.agencia.financeiro.projeto.model;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "colunas_kanban", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"empresa_id", "nome"}),
    @UniqueConstraint(columnNames = {"empresa_id", "ordem"})
})
public class ColunaKanban {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "empresa_id", nullable = false)
    private Long empresaId;

    @Column(nullable = false, length = 50)
    private String nome;

    @Column(nullable = false)
    private Integer ordem;

    @Column(nullable = false)
    private Boolean essencial = false;
}

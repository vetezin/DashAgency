package com.agencia.financeiro.compartilhado.model;

import lombok.Getter;
import lombok.Setter;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@MappedSuperclass
@Getter
public abstract class EntidadeBase {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Setter
    private Long id;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private OffsetDateTime atualizadoEm;

    @PrePersist
    protected void registrarCriacao() {
        OffsetDateTime agora = OffsetDateTime.now(ZoneOffset.UTC);
        criadoEm = agora;
        atualizadoEm = agora;
    }

    @PreUpdate
    protected void registrarAtualizacao() {
        atualizadoEm = OffsetDateTime.now(ZoneOffset.UTC);
    }
}

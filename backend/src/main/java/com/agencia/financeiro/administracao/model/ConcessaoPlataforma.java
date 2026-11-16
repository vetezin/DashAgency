package com.agencia.financeiro.administracao.model;

import com.agencia.financeiro.compartilhado.model.EntidadeBase;
import com.agencia.financeiro.usuario.model.Usuario;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "concessoes_plataforma")
@Getter
@Setter
public class ConcessaoPlataforma extends EntidadeBase {
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false, unique = true, updatable = false)
    private Usuario usuario;

    @Column(name = "ativa", nullable = false)
    private boolean ativa = false;

    @Version
    @Column(name = "versao", nullable = false)
    @Setter(lombok.AccessLevel.NONE)
    private Long versao;
}

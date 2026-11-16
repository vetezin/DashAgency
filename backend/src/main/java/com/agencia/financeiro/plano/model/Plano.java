package com.agencia.financeiro.plano.model;

import lombok.Getter;
import lombok.Setter;

import com.agencia.financeiro.compartilhado.model.EntidadeBase;
import jakarta.persistence.*;

@Entity
@Table(name = "planos")
@Getter
@Setter
public class Plano extends EntidadeBase {
    @Column(name = "codigo", nullable = false, length = 50)
    private String codigo;

    @Column(name = "nome", nullable = false, length = 120)
    private String nome;

    @Column(name = "preco_centavos", nullable = false)
    private int precoCentavos = 0;

    @Column(name = "limite_usuarios", nullable = false)
    private int limiteUsuarios = 1;

    @Column(name = "limite_clientes", nullable = false)
    private int limiteClientes = 10;

    @Column(name = "ativo", nullable = false)
    private boolean ativo = true;
}

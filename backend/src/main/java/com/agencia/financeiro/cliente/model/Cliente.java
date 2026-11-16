package com.agencia.financeiro.cliente.model;

import lombok.Getter;
import lombok.Setter;

import com.agencia.financeiro.compartilhado.model.EntidadeBase;
import com.agencia.financeiro.empresa.model.Empresa;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "clientes")
@Getter
@Setter
public class Cliente extends EntidadeBase {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @Column(name = "nome", nullable = false, length = 120)
    private String nome;

    @Column(name = "nome_empresa", nullable = false, length = 120)
    private String nomeEmpresa;

    @Column(name = "documento", nullable = false, length = 14)
    private String documento;

    @Column(name = "email", length = 255)
    private String email;

    @Column(name = "telefone", nullable = false, length = 11)
    private String telefone;

    @Column(name = "endereco", length = 255)
    private String endereco;

    @Column(name = "observacoes", columnDefinition = "text")
    private String observacoes;

    @Column(name = "ativo", nullable = false)
    private boolean ativo = true;
}

package com.agencia.financeiro.categoria.model;

import lombok.Getter;
import lombok.Setter;

import com.agencia.financeiro.categoria.enums.TipoCategoria;
import com.agencia.financeiro.compartilhado.model.EntidadeBase;
import com.agencia.financeiro.empresa.model.Empresa;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "categorias")
@Getter
@Setter
public class Categoria extends EntidadeBase {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @Column(name = "nome", nullable = false, length = 80)
    private String nome;

    @Column(name = "tipo", nullable = false, length = 20, columnDefinition = "varchar(20)")
    @Convert(converter = TipoCategoria.Conversor.class)
    private TipoCategoria tipo;

    @Column(name = "ativo", nullable = false)
    private boolean ativo = true;
}

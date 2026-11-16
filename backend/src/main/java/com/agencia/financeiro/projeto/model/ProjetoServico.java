package com.agencia.financeiro.projeto.model;

import com.agencia.financeiro.compartilhado.model.EntidadeBase;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.servico.model.Servico;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "projeto_servicos")
@Getter
@Setter
public class ProjetoServico extends EntidadeBase {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "projeto_id", nullable = false)
    private Projeto projeto;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "servico_id", nullable = false)
    private Servico servico;
    @Column(nullable = false, length = 200)
    private String descricao;
    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal quantidade;
    @Column(name = "valor_unitario", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorUnitario;
    @Column(nullable = false)
    private int ordem;
    
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "coluna_id", nullable = false)
    private ColunaKanban coluna;
    
    @Column(name = "ordem_na_coluna")
    private Integer ordemNaColuna;

    public BigDecimal getSubtotal() { return quantidade.multiply(valorUnitario).setScale(2, RoundingMode.HALF_UP); }
}

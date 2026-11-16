package com.agencia.financeiro.receita.model;

import lombok.Getter;
import lombok.Setter;

import com.agencia.financeiro.categoria.model.Categoria;
import com.agencia.financeiro.cliente.model.Cliente;
import com.agencia.financeiro.compartilhado.model.EntidadeBase;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.projeto.model.Projeto;
import com.agencia.financeiro.orcamento.model.Orcamento;
import com.agencia.financeiro.receita.enums.StatusReceita;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "receitas")
@Getter
@Setter
public class Receita extends EntidadeBase {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "projeto_id", nullable = false)
    private Projeto projeto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    // A FK composta da V02 garante que o orçamento pertence à empresa da receita.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "orcamento_id")
    private Orcamento orcamento;

    @Column(name = "valor", nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    @Column(name = "valor_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorTotal;

    @Column(name = "data_vencimento", nullable = false)
    private LocalDate dataVencimento;

    @Column(name = "status", nullable = false, length = 20)
    @Convert(converter = StatusReceita.Conversor.class)
    private StatusReceita status;

    @Column(name = "descricao", length = 255)
    private String descricao;

    @Column(name = "grupo_parcelamento_id", nullable = false)
    private UUID grupoParcelamentoId;

    @Column(name = "numero_parcela", nullable = false)
    private int numeroParcela;

    @Column(name = "quantidade_parcelas", nullable = false)
    private int quantidadeParcelas;
}

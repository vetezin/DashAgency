package com.agencia.financeiro.projeto.model;

import lombok.Getter;
import lombok.Setter;

import com.agencia.financeiro.cliente.model.Cliente;
import com.agencia.financeiro.compartilhado.model.EntidadeBase;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.projeto.enums.StatusProjeto;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "projetos")
@Getter
@Setter
public class Projeto extends EntidadeBase {
    @jakarta.persistence.OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "orcamento_id", unique = true)
    private com.agencia.financeiro.orcamento.model.Orcamento orcamento;

    @Column(name = "motivo_cancelamento", columnDefinition = "text")
    private String motivoCancelamento;

    @jakarta.persistence.OneToMany(mappedBy = "projeto", cascade = jakarta.persistence.CascadeType.ALL, orphanRemoval = true)
    @jakarta.persistence.OrderBy("ordem ASC")
    private java.util.List<ProjetoServico> servicos = new java.util.ArrayList<>();
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @Column(name = "nome", nullable = false, length = 120)
    private String nome;

    @Column(name = "receita_prevista", nullable = false, precision = 12, scale = 2)
    private BigDecimal receitaPrevista = BigDecimal.ZERO;

    @Column(name = "custo_previsto", nullable = false, precision = 12, scale = 2)
    private BigDecimal custoPrevisto = BigDecimal.ZERO;

    @Column(nullable = false, length = 30, columnDefinition = "varchar(30)")
    @Convert(converter = StatusProjeto.Conversor.class)
    private StatusProjeto status = StatusProjeto.PLANEJADO;

    @Column(name = "descricao", columnDefinition = "text")
    private String descricao;
    
    @Column(name = "valor_negociado", precision = 12, scale = 2)
    private BigDecimal valorNegociado;
}

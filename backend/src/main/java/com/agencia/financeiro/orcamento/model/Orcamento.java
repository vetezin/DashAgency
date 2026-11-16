package com.agencia.financeiro.orcamento.model;

import lombok.Getter;
import lombok.Setter;

import com.agencia.financeiro.orcamento.enums.OrcamentoStatus;
import com.agencia.financeiro.compartilhado.model.EntidadeBase;
import com.agencia.financeiro.empresa.model.Empresa;
import java.math.BigDecimal;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "orcamentos")
@Getter
@Setter
public class Orcamento extends EntidadeBase {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @Column(name = "descricao", nullable = false, length = 200)
    private String descricao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private com.agencia.financeiro.cliente.model.Cliente cliente;

    @Column(name = "valor_sugerido", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorSugerido;

    @Column(name = "valor_final", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorFinal;

    @OneToOne(mappedBy = "orcamento", fetch = FetchType.LAZY)
    private com.agencia.financeiro.projeto.model.Projeto projeto;

    @Column(name = "status", nullable = false, length = 20)
    @Convert(converter = OrcamentoStatus.Conversor.class)
    private OrcamentoStatus status = OrcamentoStatus.PENDENTE;

    @Column(name = "data_emissao", nullable = false)
    private LocalDate dataEmissao;

    @OneToMany(mappedBy = "orcamento", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordem ASC")
    private java.util.List<OrcamentoServico> servicos = new java.util.ArrayList<>();

}
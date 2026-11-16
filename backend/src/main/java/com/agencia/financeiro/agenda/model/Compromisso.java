package com.agencia.financeiro.agenda.model;

import com.agencia.financeiro.agenda.enums.TipoCompromisso;
import com.agencia.financeiro.cliente.model.Cliente;
import com.agencia.financeiro.compartilhado.model.EntidadeBase;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.projeto.model.Projeto;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalTime;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "agenda_compromissos")
@Getter
@Setter
public class Compromisso extends EntidadeBase {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;
    @Column(nullable = false, length = 120)
    private String titulo;
    @Column(nullable = false)
    private LocalDate data;
    @Column(name = "hora_inicio")
    private LocalTime horaInicio;
    @Column(name = "hora_fim")
    private LocalTime horaFim;
    @Column(name = "dia_inteiro", nullable = false)
    private boolean diaInteiro;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "projeto_id")
    private Projeto projeto;
    @Convert(converter = TipoCompromisso.Conversor.class)
    @Column(nullable = false, length = 20, columnDefinition = "varchar(20)")
    private TipoCompromisso tipo;
    @Column(length = 2000)
    private String observacoes;
}

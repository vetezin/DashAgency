package com.agencia.financeiro.assinatura.model;

import lombok.Getter;
import lombok.Setter;

import com.agencia.financeiro.assinatura.enums.StatusAssinatura;
import com.agencia.financeiro.compartilhado.model.EntidadeBase;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.plano.model.Plano;
import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "assinaturas")
@Getter
@Setter
public class Assinatura extends EntidadeBase {
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plano_id", nullable = false)
    private Plano plano;

    @Column(name = "status", nullable = false, length = 20)
    @Convert(converter = StatusAssinatura.Conversor.class)
    private StatusAssinatura status = StatusAssinatura.PENDENTE;

    @Column(name = "inicia_em")
    private OffsetDateTime iniciaEm;

    @Column(name = "expira_em")
    private OffsetDateTime expiraEm;

    @Version
    @Column(name = "versao", nullable = false)
    @Setter(lombok.AccessLevel.NONE)
    private Long versao;
}

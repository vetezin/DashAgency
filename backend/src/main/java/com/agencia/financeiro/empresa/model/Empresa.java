package com.agencia.financeiro.empresa.model;

import lombok.Getter;
import lombok.Setter;

import com.agencia.financeiro.compartilhado.model.EntidadeBase;
import com.agencia.financeiro.empresa.enums.StatusEmpresa;
import jakarta.persistence.*;

@Entity
@Table(name = "empresas")
@Getter
@Setter
public class Empresa extends EntidadeBase {
    @Column(name = "nome", nullable = false, length = 120)
    private String nome;

    @Column(name = "status", nullable = false, length = 20)
    @Convert(converter = StatusEmpresa.Conversor.class)
    private StatusEmpresa status = StatusEmpresa.ATIVA;

    @Column(name = "cnpj", length = 14)
    private String cnpj;

    @Column(name = "email", length = 255)
    private String email;

    @Column(name = "telefone", length = 11)
    private String telefone;

    @Column(name = "endereco", length = 255)
    private String endereco;

    @Column(name = "site", length = 255)
    private String site;

    @Column(name = "fuso_horario", nullable = false, length = 50)
    private String fusoHorario = "America/Sao_Paulo";
}

package com.agencia.financeiro.usuario.model;

import lombok.Getter;
import lombok.Setter;

import com.agencia.financeiro.compartilhado.model.EntidadeBase;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.usuario.enums.PerfilUsuario;
import jakarta.persistence.*;

@Entity
@Table(name = "usuarios")
@Getter
@Setter
public class Usuario extends EntidadeBase {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @Column(name = "nome", nullable = false, length = 120)
    private String nome;

    @Column(name = "nome_usuario", nullable = false, length = 30)
    private String nomeUsuario;

    @Column(name = "email", nullable = false, length = 255)
    private String email;

    @Column(name = "hash_senha", nullable = false, length = 255)
    private String hashSenha;

    @Column(name = "ativo", nullable = false)
    private boolean ativo = true;

    @Column(name = "modo_escuro", nullable = false)
    private boolean modoEscuro = false;

    @Column(name = "perfil", nullable = false, length = 20)
    @Convert(converter = PerfilUsuario.Conversor.class)
    private PerfilUsuario perfil = PerfilUsuario.PROPRIETARIO;
}

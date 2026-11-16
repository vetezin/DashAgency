package com.agencia.financeiro.autenticacao.service;

import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class UsuarioAutenticadoService {
    public UsuarioAutenticado exigirUsuarioAtual() {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao == null || !autenticacao.isAuthenticated()
                || !(autenticacao.getPrincipal() instanceof UsuarioAutenticado usuarioAutenticado)) {
            throw new ExcecaoApi(HttpStatus.UNAUTHORIZED, "Credenciais nao informadas.");
        }
        return usuarioAutenticado;
    }

    public UsuarioAutenticado exigirEditor() {
        return exigirEditor("Voce nao possui permissao para esta operacao.");
    }

    public UsuarioAutenticado exigirEditor(String mensagem) {
        UsuarioAutenticado usuarioAutenticado = exigirUsuarioAtual();
        if (!usuarioAutenticado.perfil().equals("owner") && !usuarioAutenticado.perfil().equals("admin")) {
            throw new ExcecaoApi(HttpStatus.FORBIDDEN, mensagem);
        }
        return usuarioAutenticado;
    }

    public UsuarioAutenticado exigirProprietario() {
        UsuarioAutenticado usuarioAutenticado = exigirUsuarioAtual();
        if (!usuarioAutenticado.perfil().equals("owner")) {
            throw new ExcecaoApi(HttpStatus.FORBIDDEN, "Somente o proprietario pode desativar a empresa.");
        }
        return usuarioAutenticado;
    }
}

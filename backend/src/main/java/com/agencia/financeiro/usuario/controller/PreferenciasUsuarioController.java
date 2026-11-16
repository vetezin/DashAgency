package com.agencia.financeiro.usuario.controller;

import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.usuario.dto.PreferenciasUsuarioRequest;
import com.agencia.financeiro.usuario.dto.PreferenciasUsuarioResponse;
import com.agencia.financeiro.usuario.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "autenticacaoBearer")
@RestController
@RequestMapping("/api/usuario/preferencias")
public class PreferenciasUsuarioController {
    private final UsuarioService usuarios;
    private final UsuarioAutenticadoService usuarioAtual;

    public PreferenciasUsuarioController(UsuarioService usuarios, UsuarioAutenticadoService usuarioAtual) {
        this.usuarios = usuarios;
        this.usuarioAtual = usuarioAtual;
    }

    @GetMapping
    public PreferenciasUsuarioResponse obter() {
        UsuarioAutenticado usuario = usuarioAtual.exigirUsuarioAtual();
        return usuarios.obterPreferencias(usuario.usuarioId(), usuario.empresaId());
    }

    @PutMapping
    public PreferenciasUsuarioResponse atualizar(@Valid @RequestBody PreferenciasUsuarioRequest requisicao) {
        UsuarioAutenticado usuario = usuarioAtual.exigirUsuarioAtual();
        return usuarios.atualizarPreferencias(usuario.usuarioId(), usuario.empresaId(), requisicao);
    }
}

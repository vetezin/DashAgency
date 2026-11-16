package com.agencia.financeiro.autenticacao.controller;

import com.agencia.financeiro.autenticacao.dto.AutenticacaoRequest;
import com.agencia.financeiro.autenticacao.dto.CadastroEmpresaRequest;
import com.agencia.financeiro.autenticacao.dto.AutenticacaoResponse;
import com.agencia.financeiro.autenticacao.dto.CadastroEmpresaResponse;
import com.agencia.financeiro.autenticacao.dto.UsuarioAtualResponse;
import com.agencia.financeiro.autenticacao.service.AutenticacaoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
public class AutenticacaoController {
    private final AutenticacaoService servico;

    public AutenticacaoController(AutenticacaoService servico) {
        this.servico = servico;
    }

    @PostMapping({"/api/autenticacao/entrar", "/api/auth/login"})
    public AutenticacaoResponse autenticar(@Valid @RequestBody AutenticacaoRequest requisicao) {
        return servico.autenticar(requisicao);
    }

    @PostMapping({"/api/autenticacao/cadastrar-empresa", "/api/auth/register-company"})
    @ResponseStatus(HttpStatus.CREATED)
    public CadastroEmpresaResponse cadastrar(@Valid @RequestBody CadastroEmpresaRequest requisicao) {
        return servico.cadastrar(requisicao);
    }

    @GetMapping({"/api/autenticacao/usuario-atual", "/api/auth/me"})
    @io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "autenticacaoBearer")
    public UsuarioAtualResponse obterUsuarioAtual() {
        return servico.obterUsuarioAtual();
    }
}

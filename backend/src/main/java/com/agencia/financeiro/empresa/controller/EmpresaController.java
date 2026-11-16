package com.agencia.financeiro.empresa.controller;

import com.agencia.financeiro.empresa.dto.AtualizacaoEmpresaRequest;
import com.agencia.financeiro.empresa.dto.EmpresaResponse;
import com.agencia.financeiro.empresa.service.EmpresaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "autenticacaoBearer")
@RestController
@RequestMapping({"/api/empresas/atual", "/api/companies/me"})
public class EmpresaController {
    private final EmpresaService servico;

    public EmpresaController(EmpresaService servico) {
        this.servico = servico;
    }

    @GetMapping
    public EmpresaResponse buscar() {
        return servico.buscar();
    }

    @PutMapping
    public EmpresaResponse atualizar(@Valid @RequestBody AtualizacaoEmpresaRequest requisicao) {
        return servico.atualizar(requisicao);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desativar() {
        servico.desativar();
    }
}

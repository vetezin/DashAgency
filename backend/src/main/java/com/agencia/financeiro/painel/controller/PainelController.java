package com.agencia.financeiro.painel.controller;

import com.agencia.financeiro.painel.dto.PainelResponse;
import com.agencia.financeiro.painel.service.PainelService;
import org.springframework.web.bind.annotation.*;

@io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "autenticacaoBearer")
@RestController
public class PainelController {
    private final PainelService servico;
    public PainelController(PainelService servico) { this.servico = servico; }

    @GetMapping({"/api/painel/resumo", "/api/dashboard/overview"})
    public PainelResponse obterResumo() { return servico.obterResumo(); }
}

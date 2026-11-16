package com.agencia.financeiro.saude.controller;

import com.agencia.financeiro.saude.service.SaudeService;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SaudeController {
    private final SaudeService saude;

    public SaudeController(SaudeService saude) {
        this.saude = saude;
    }

    @GetMapping("/")
    public Map<String, String> obterInicio() {
        return saude.obterInicio();
    }

    @GetMapping({"/api/saude", "/api/health"})
    public Map<String, String> verificarSaude() {
        return saude.verificarSaude();
    }
}

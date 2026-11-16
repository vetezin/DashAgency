package com.agencia.financeiro.saude.service;

import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class SaudeService {
    public Map<String, String> obterInicio() {
        return Map.of("mensagem", "API do painel financeiro disponivel");
    }

    public Map<String, String> verificarSaude() {
        return Map.of("status", "ok");
    }
}

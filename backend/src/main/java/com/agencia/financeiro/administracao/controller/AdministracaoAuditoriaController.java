package com.agencia.financeiro.administracao.controller;

import com.agencia.financeiro.administracao.dto.AuditoriaPlataformaResponse;
import com.agencia.financeiro.administracao.service.AdministracaoConsultaService;
import com.agencia.financeiro.compartilhado.dto.PaginaResponse;
import java.time.OffsetDateTime;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/administracao/auditoria")
public class AdministracaoAuditoriaController {
    private final AdministracaoConsultaService consultas;

    public AdministracaoAuditoriaController(AdministracaoConsultaService consultas) { this.consultas = consultas; }

    @GetMapping
    public PaginaResponse<AuditoriaPlataformaResponse> listar(
            @RequestParam(name = "empresa_id", required = false) Long empresaId,
            @RequestParam(name = "ator_usuario_id", required = false) Long atorId,
            @RequestParam(required = false) String acao,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime fim,
            @RequestParam(name = "page", defaultValue = "1") int pagina,
            @RequestParam(name = "size", defaultValue = "20") int tamanho) {
        return consultas.auditoria(empresaId, atorId, acao, inicio, fim, pagina, tamanho);
    }
}

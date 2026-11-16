package com.agencia.financeiro.administracao.controller;

import com.agencia.financeiro.administracao.dto.*;
import com.agencia.financeiro.administracao.service.AdministracaoAssinaturaService;
import com.agencia.financeiro.administracao.service.AdministracaoConsultaService;
import com.agencia.financeiro.compartilhado.dto.PaginaResponse;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/administracao/assinaturas")
public class AdministracaoAssinaturaController {
    private final AdministracaoConsultaService consultas;
    private final AdministracaoAssinaturaService comandos;

    public AdministracaoAssinaturaController(AdministracaoConsultaService consultas,
            AdministracaoAssinaturaService comandos) {
        this.consultas = consultas;
        this.comandos = comandos;
    }

    @GetMapping
    public PaginaResponse<AssinaturaAdministrativaResponse> listar(
            @RequestParam(name = "empresa_id", required = false) Long empresaId,
            @RequestParam(required = false) String status,
            @RequestParam(name = "page", defaultValue = "1") int pagina,
            @RequestParam(name = "size", defaultValue = "20") int tamanho) {
        return consultas.assinaturas(empresaId, status, pagina, tamanho);
    }

    @GetMapping("/{id}")
    public AssinaturaAdministrativaResponse buscar(@PathVariable Long id) { return consultas.assinatura(id); }

    @PostMapping("/{id}/ativar")
    public AssinaturaAdministrativaResponse ativar(@PathVariable Long id, @RequestBody ValidadeAssinaturaRequest corpo) {
        return comandos.ativar(id, corpo);
    }

    @PostMapping("/{id}/suspender")
    public AssinaturaAdministrativaResponse suspender(@PathVariable Long id, @RequestBody AcaoAssinaturaRequest corpo) {
        return comandos.suspender(id, corpo);
    }

    @PostMapping("/{id}/reativar")
    public AssinaturaAdministrativaResponse reativar(@PathVariable Long id, @RequestBody ValidadeAssinaturaRequest corpo) {
        return comandos.reativar(id, corpo);
    }

    @PostMapping("/{id}/validade")
    public AssinaturaAdministrativaResponse validade(@PathVariable Long id, @RequestBody ValidadeAssinaturaRequest corpo) {
        return comandos.alterarValidade(id, corpo);
    }
}

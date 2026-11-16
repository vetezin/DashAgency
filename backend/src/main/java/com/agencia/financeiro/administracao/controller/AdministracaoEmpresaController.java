package com.agencia.financeiro.administracao.controller;

import com.agencia.financeiro.administracao.dto.EmpresaAdministrativaResponse;
import com.agencia.financeiro.administracao.service.AdministracaoConsultaService;
import com.agencia.financeiro.compartilhado.dto.PaginaResponse;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/administracao/empresas")
public class AdministracaoEmpresaController {
    private final AdministracaoConsultaService consultas;

    public AdministracaoEmpresaController(AdministracaoConsultaService consultas) { this.consultas = consultas; }

    @GetMapping
    public PaginaResponse<EmpresaAdministrativaResponse> listar(
            @RequestParam(required = false) String busca,
            @RequestParam(name = "status_empresa", required = false) String statusEmpresa,
            @RequestParam(name = "status_assinatura", required = false) String statusAssinatura,
            @RequestParam(name = "page", defaultValue = "1") int pagina,
            @RequestParam(name = "size", defaultValue = "20") int tamanho) {
        return consultas.empresas(busca, statusEmpresa, statusAssinatura, pagina, tamanho);
    }

    @GetMapping("/{id}")
    public EmpresaAdministrativaResponse buscar(@PathVariable Long id) { return consultas.empresa(id); }
}

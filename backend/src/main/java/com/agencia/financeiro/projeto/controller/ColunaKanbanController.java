package com.agencia.financeiro.projeto.controller;

import com.agencia.financeiro.projeto.dto.ColunaKanbanRequest;
import com.agencia.financeiro.projeto.dto.ColunaKanbanResponse;
import com.agencia.financeiro.projeto.service.ColunaKanbanService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projetos/colunas-kanban")
public class ColunaKanbanController {
    private final ColunaKanbanService service;

    public ColunaKanbanController(ColunaKanbanService service) { 
        this.service = service; 
    }

    @GetMapping
    public List<ColunaKanbanResponse> listar() {
        return service.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ColunaKanbanResponse criar(@Valid @RequestBody ColunaKanbanRequest requisicao) {
        return service.criar(requisicao);
    }

    @PatchMapping("/{id}")
    public ColunaKanbanResponse renomear(@PathVariable Long id, @Valid @RequestBody ColunaKanbanRequest request) {
        return service.renomear(id, request);
    }

    @PutMapping("/ordem")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reordenar(@Valid @RequestBody com.agencia.financeiro.projeto.dto.OrdemColunasKanbanRequest request) {
        service.reordenar(request.ids());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) {
        service.excluir(id);
    }
}

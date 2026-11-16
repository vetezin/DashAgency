package com.agencia.financeiro.agenda.controller;

import com.agencia.financeiro.agenda.dto.CompromissoRequest;
import com.agencia.financeiro.agenda.dto.CompromissoResponse;
import com.agencia.financeiro.agenda.service.AgendaService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "autenticacaoBearer")
@RestController
@RequestMapping("/api/agenda/compromissos")
public class AgendaController {
    private final AgendaService servico;
    public AgendaController(AgendaService servico) { this.servico = servico; }

    @GetMapping
    public List<CompromissoResponse> listar(
            @RequestParam("data_inicio") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam("data_fim") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        return servico.listar(inicio, fim);
    }
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CompromissoResponse criar(@Valid @RequestBody CompromissoRequest requisicao) {
        return servico.criar(requisicao);
    }
    @GetMapping("/{id}")
    public CompromissoResponse buscar(@PathVariable Long id) { return servico.buscar(id); }
    @PutMapping("/{id}")
    public CompromissoResponse atualizar(@PathVariable Long id, @Valid @RequestBody CompromissoRequest requisicao) {
        return servico.atualizar(id, requisicao);
    }
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) { servico.excluir(id); }
}

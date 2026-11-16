package com.agencia.financeiro.servico.controller;

import com.agencia.financeiro.compartilhado.dto.AlteracaoAtividadeRequest;
import com.agencia.financeiro.compartilhado.dto.PaginaResponse;
import com.agencia.financeiro.servico.dto.ServicoRequest;
import com.agencia.financeiro.servico.dto.ServicoResponse;
import com.agencia.financeiro.servico.service.ServicoService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "autenticacaoBearer")
@RestController
@RequestMapping("/api/servicos")
public class ServicoController {
    private final ServicoService servico;

    public ServicoController(ServicoService servico) { this.servico = servico; }

    @GetMapping
    public PaginaResponse<ServicoResponse> listar(
            @RequestParam(required = false) @Size(max = 150) String busca,
            @RequestParam(defaultValue = "todos") @Pattern(regexp = "todos|ativo|inativo|all|active|inactive") String status,
            @RequestParam(name = "page", defaultValue = "1") int pagina,
            @RequestParam(name = "size", defaultValue = "20") int tamanho) {
        return servico.listar(busca, status, pagina, tamanho);
    }

    @GetMapping("/{id}")
    public ServicoResponse buscar(@PathVariable Long id) { return servico.buscar(id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ServicoResponse criar(@Valid @RequestBody ServicoRequest requisicao) { return servico.criar(requisicao); }

    @PutMapping("/{id}")
    public ServicoResponse atualizar(@PathVariable Long id, @Valid @RequestBody ServicoRequest requisicao) {
        return servico.atualizar(id, requisicao);
    }

    @PatchMapping("/{id}/status")
    public ServicoResponse alterarStatus(@PathVariable Long id, @Valid @RequestBody AlteracaoAtividadeRequest requisicao) {
        return servico.alterarStatus(id, requisicao.ativo());
    }
}

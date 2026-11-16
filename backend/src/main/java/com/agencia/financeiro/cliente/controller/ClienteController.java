package com.agencia.financeiro.cliente.controller;

import com.agencia.financeiro.cliente.dto.ClienteRequest;
import com.agencia.financeiro.cliente.dto.ClienteResponse;
import com.agencia.financeiro.cliente.service.ClienteService;
import com.agencia.financeiro.compartilhado.dto.AlteracaoAtividadeRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "autenticacaoBearer")
@RestController
@RequestMapping({"/api/clientes", "/api/clients"})
public class ClienteController {
    private final ClienteService servico;

    public ClienteController(ClienteService servico) {
        this.servico = servico;
    }

    @GetMapping
    public com.agencia.financeiro.compartilhado.dto.PaginaResponse<ClienteResponse> listar(
            @RequestParam(required = false) @Size(max = 120) String busca,
            @io.swagger.v3.oas.annotations.Parameter(hidden = true)
            @RequestParam(name = "search", required = false) @Size(max = 120) String buscaLegada,
            @RequestParam(defaultValue = "todos") @Pattern(regexp = "todos|ativo|inativo|all|active|inactive") String status,
            @RequestParam(name = "page", defaultValue = "1") int pagina,
            @RequestParam(name = "size", defaultValue = "20") int tamanho) {
        return servico.listar(busca != null ? busca : buscaLegada, status, pagina, tamanho);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClienteResponse criar(@Valid @RequestBody ClienteRequest requisicao) {
        return servico.criar(requisicao);
    }

    @GetMapping("/{id}")
    public ClienteResponse buscar(@PathVariable Long id) {
        return servico.buscar(id);
    }

    @PutMapping("/{id}")
    public ClienteResponse atualizar(@PathVariable Long id, @Valid @RequestBody ClienteRequest requisicao) {
        return servico.atualizar(id, requisicao);
    }

    @PatchMapping("/{id}/status")
    public ClienteResponse alterarStatus(@PathVariable Long id, @Valid @RequestBody AlteracaoAtividadeRequest requisicao) {
        return servico.alterarStatus(id, requisicao.ativo());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) {
        servico.excluir(id);
    }
}

package com.agencia.financeiro.categoria.controller;

import com.agencia.financeiro.categoria.dto.CategoriaRequest;
import com.agencia.financeiro.categoria.dto.CategoriaResponse;
import com.agencia.financeiro.categoria.service.CategoriaService;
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
@RequestMapping({"/api/categorias", "/api/categories"})
public class CategoriaController {
    private final CategoriaService servico;

    public CategoriaController(CategoriaService servico) {
        this.servico = servico;
    }

    @GetMapping
    public com.agencia.financeiro.compartilhado.dto.PaginaResponse<CategoriaResponse> listar(
            @RequestParam(required = false) @Size(max = 80) String busca,
            @io.swagger.v3.oas.annotations.Parameter(hidden = true)
            @RequestParam(name = "search", required = false) @Size(max = 80) String buscaLegada,
            @RequestParam(required = false) @Pattern(regexp = "todos|receita|despesa|all|revenue|expense") String tipo,
            @io.swagger.v3.oas.annotations.Parameter(hidden = true)
            @RequestParam(name = "type", defaultValue = "todos") @Pattern(regexp = "todos|receita|despesa|all|revenue|expense") String tipoLegado,
            @RequestParam(defaultValue = "todos") @Pattern(regexp = "todos|ativo|inativo|all|active|inactive") String status,
            @RequestParam(name = "page", defaultValue = "1") int pagina,
            @RequestParam(name = "size", defaultValue = "20") int tamanho) {
        return servico.listar(busca != null ? busca : buscaLegada, tipo != null ? tipo : tipoLegado, status, pagina, tamanho);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoriaResponse criar(@Valid @RequestBody CategoriaRequest requisicao) {
        return servico.criar(requisicao);
    }

    @GetMapping("/{id}")
    public CategoriaResponse buscar(@PathVariable Long id) {
        return servico.buscar(id);
    }

    @PutMapping("/{id}")
    public CategoriaResponse atualizar(@PathVariable Long id, @Valid @RequestBody CategoriaRequest requisicao) {
        return servico.atualizar(id, requisicao);
    }

    @PatchMapping("/{id}/status")
    public CategoriaResponse alterarStatus(@PathVariable Long id, @Valid @RequestBody AlteracaoAtividadeRequest requisicao) {
        return servico.alterarStatus(id, requisicao.ativo());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) {
        servico.excluir(id);
    }
}

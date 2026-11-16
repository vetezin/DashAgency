package com.agencia.financeiro.receita.controller;

import com.agencia.financeiro.receita.dto.AlteracaoStatusReceitaRequest;
import com.agencia.financeiro.receita.dto.AtualizacaoReceitaRequest;
import com.agencia.financeiro.receita.dto.CadastroReceitaRequest;
import com.agencia.financeiro.receita.dto.ReceitaResponse;
import com.agencia.financeiro.receita.service.ReceitaService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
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
@RequestMapping({"/api/receitas", "/api/revenues"})
@Validated
public class ReceitaController {
    private final ReceitaService servico;

    public ReceitaController(ReceitaService servico) {
        this.servico = servico;
    }

    @GetMapping
    public com.agencia.financeiro.compartilhado.dto.PaginaResponse<ReceitaResponse> listar(
            @RequestParam(required = false) @Size(max = 120) String busca,
            @io.swagger.v3.oas.annotations.Parameter(hidden = true)
            @RequestParam(name = "search", required = false) @Size(max = 120) String buscaLegada,
            @RequestParam(defaultValue = "todos") @Pattern(regexp = "todos|recebido|pendente|cancelado|all|received|pending|cancelled") String status,
            @RequestParam(name = "projeto_id", required = false) Long projetoId,
            @RequestParam(name = "categoria_id", required = false) Long categoriaId,
            @io.swagger.v3.oas.annotations.Parameter(hidden = true)
            @RequestParam(name = "project_id", required = false) Long projetoIdLegado,
            @io.swagger.v3.oas.annotations.Parameter(hidden = true)
            @RequestParam(name = "category_id", required = false) Long categoriaIdLegado,
            @RequestParam(name = "page", defaultValue = "1") int pagina,
            @RequestParam(name = "size", defaultValue = "20") int tamanho) {
        return servico.listar(busca != null ? busca : buscaLegada, status,
            projetoId != null ? projetoId : projetoIdLegado, categoriaId != null ? categoriaId : categoriaIdLegado, pagina, tamanho);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public List<ReceitaResponse> criar(@Valid @RequestBody CadastroReceitaRequest requisicao) {
        return servico.criar(requisicao);
    }

    @GetMapping("/{id}")
    public ReceitaResponse buscar(@PathVariable Long id) {
        return servico.buscar(id);
    }

    @PutMapping("/{id}")
    public ReceitaResponse atualizar(@PathVariable Long id, @Valid @RequestBody AtualizacaoReceitaRequest requisicao) {
        return servico.atualizar(id, requisicao);
    }

    @PatchMapping("/{id}/status")
    public ReceitaResponse alterarStatus(@PathVariable Long id, @Valid @RequestBody AlteracaoStatusReceitaRequest requisicao) {
        return servico.alterarStatus(id, requisicao.status());
    }

    @DeleteMapping({"/grupos/{grupoId}", "/groups/{grupoId}"})
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluirGrupo(@PathVariable UUID grupoId) {
        servico.excluirGrupo(grupoId);
    }
}

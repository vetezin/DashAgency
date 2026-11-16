package com.agencia.financeiro.orcamento.controller;

import com.agencia.financeiro.orcamento.dto.AlteracaoStatusOrcamentoRequest;
import com.agencia.financeiro.orcamento.dto.OrcamentoRequest;
import com.agencia.financeiro.orcamento.dto.OrcamentoResponse;
import com.agencia.financeiro.orcamento.service.OrcamentoService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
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
@RequestMapping({"/api/orcamentos", "/api/budgets"})
public class OrcamentoController {
    private final OrcamentoService servico;

    public OrcamentoController(OrcamentoService servico) {
        this.servico = servico;
    }

    @GetMapping
    public com.agencia.financeiro.compartilhado.dto.PaginaResponse<OrcamentoResponse> listar(
            @RequestParam(required = false) @Size(max = 200) String busca,
            @io.swagger.v3.oas.annotations.Parameter(hidden = true)
            @RequestParam(name = "search", required = false) @Size(max = 200) String buscaLegada,
            @RequestParam(defaultValue = "todos") @Pattern(regexp = "todos|pendente|aprovado|reprovado|all") String status,
            @RequestParam(name = "data_inicio", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(name = "data_fim", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @RequestParam(name = "empresa_id", required = false) Long empresaId,
            @io.swagger.v3.oas.annotations.Parameter(hidden = true)
            @RequestParam(name = "empresaId", required = false) Long empresaIdLegado,
            @RequestParam(name = "page", defaultValue = "1") int pagina,
            @RequestParam(name = "size", defaultValue = "20") int tamanho) {
        return servico.listar(busca != null ? busca : buscaLegada, status, dataInicio, dataFim, empresaId != null ? empresaId : empresaIdLegado, pagina, tamanho);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrcamentoResponse criar(@Valid @RequestBody OrcamentoRequest requisicao) {
        return servico.criar(requisicao);
    }

    @GetMapping("/{id}")
    public OrcamentoResponse buscar(@PathVariable Long id) {
        return servico.buscar(id);
    }

    @PutMapping("/{id}")
    public OrcamentoResponse atualizar(@PathVariable Long id, @Valid @RequestBody OrcamentoRequest requisicao) {
        return servico.atualizar(id, requisicao);
    }

    @PatchMapping("/{id}/status")
    public OrcamentoResponse alterarStatus(@PathVariable Long id,
            @Valid @RequestBody AlteracaoStatusOrcamentoRequest requisicao) {
        return servico.alterarStatus(id, requisicao.status());
    }

    @PostMapping("/{id}/aprovar")
    @ResponseStatus(HttpStatus.CREATED)
    public com.agencia.financeiro.projeto.dto.ProjetoResponse aprovar(@PathVariable Long id,
            @Valid @RequestBody com.agencia.financeiro.orcamento.dto.AprovacaoOrcamentoRequest requisicao) {
        return servico.aprovar(id, requisicao);
    }

    @PostMapping("/{id}/projeto")
    @ResponseStatus(HttpStatus.CREATED)
    public com.agencia.financeiro.projeto.dto.ProjetoResponse converter(@PathVariable Long id,
            @Valid @RequestBody com.agencia.financeiro.projeto.dto.ConversaoOrcamentoRequest requisicao) {
        return servico.converter(id, requisicao);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) {
        servico.excluir(id);
    }
}
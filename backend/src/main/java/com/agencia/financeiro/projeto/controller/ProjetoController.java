package com.agencia.financeiro.projeto.controller;

import com.agencia.financeiro.projeto.dto.AlteracaoStatusProjetoRequest;
import com.agencia.financeiro.projeto.dto.ProjetoRequest;
import com.agencia.financeiro.projeto.dto.ProjetoResponse;
import com.agencia.financeiro.projeto.service.ProjetoService;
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
@RequestMapping({"/api/projetos", "/api/projects"})
public class ProjetoController {
    private final ProjetoService servico;

    public ProjetoController(ProjetoService servico) {
        this.servico = servico;
    }

    @GetMapping
    public com.agencia.financeiro.compartilhado.dto.PaginaResponse<ProjetoResponse> listar(
            @RequestParam(required = false) @Size(max = 120) String busca,
            @io.swagger.v3.oas.annotations.Parameter(hidden = true)
            @RequestParam(name = "search", required = false) @Size(max = 120) String buscaLegada,
            @RequestParam(defaultValue = "todos")
            @Pattern(regexp = "todos|planejado|ativo|pausado|concluido|cancelado|all|planned|active|paused|completed|cancelled") String status,
            @RequestParam(name = "page", defaultValue = "1") int pagina,
            @RequestParam(name = "size", defaultValue = "20") int tamanho) {
        return servico.listar(busca != null ? busca : buscaLegada, status, pagina, tamanho);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProjetoResponse criar(@Valid @RequestBody ProjetoRequest requisicao) {
        return servico.criar(requisicao);
    }

    @GetMapping("/{id}")
    public ProjetoResponse buscar(@PathVariable Long id) {
        return servico.buscar(id);
    }

    @PutMapping("/{id}")
    public ProjetoResponse atualizar(@PathVariable Long id, @Valid @RequestBody ProjetoRequest requisicao) {
        return servico.atualizar(id, requisicao);
    }

    @PatchMapping("/{id}/status")
    public ProjetoResponse alterarStatus(@PathVariable Long id, @Valid @RequestBody AlteracaoStatusProjetoRequest requisicao) {
        return servico.alterarStatus(id, requisicao.status(), requisicao.motivoCancelamento());
    }

    @GetMapping("/{id}/servicos")
    public List<com.agencia.financeiro.projeto.dto.ProjetoServicoResponse> listarServicos(@PathVariable Long id) {
        return servico.listarServicos(id);
    }

    @PostMapping("/{id}/servicos")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void adicionarServico(@PathVariable Long id, @Valid @RequestBody com.agencia.financeiro.projeto.dto.AdicionarProjetoServicoRequest request) {
        servico.adicionarServico(id, request.servicoId(), request.quantidade());
    }

    @PatchMapping("/{id}/servicos/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void atualizarServico(@PathVariable Long id, @PathVariable Long itemId,
            @Valid @RequestBody com.agencia.financeiro.projeto.dto.QuantidadeProjetoServicoRequest request) {
        servico.atualizarQuantidadeServico(id, itemId, request.quantidade());
    }

    @PatchMapping("/{id}/servicos/{itemId}/coluna")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void moverServico(@PathVariable Long id, @PathVariable Long itemId,
            @Valid @RequestBody com.agencia.financeiro.projeto.dto.MoverProjetoServicoRequest request) {
        servico.moverServicoParaColuna(id, itemId, request.colunaId());
    }

    @DeleteMapping("/{id}/servicos/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removerServico(@PathVariable Long id, @PathVariable Long itemId) {
        servico.removerServico(id, itemId);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) {
        servico.excluir(id);
    }
}

package com.agencia.financeiro.projeto.service;

import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import com.agencia.financeiro.projeto.dao.ColunaKanbanRepository;
import com.agencia.financeiro.projeto.dto.ColunaKanbanRequest;
import com.agencia.financeiro.projeto.dto.ColunaKanbanResponse;
import com.agencia.financeiro.projeto.model.ColunaKanban;
import com.agencia.financeiro.projeto.model.Projeto;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ColunaKanbanService {
    private final ColunaKanbanRepository colunas;
    private final UsuarioAutenticadoService usuarioAtual;

    public ColunaKanbanService(ColunaKanbanRepository colunas, UsuarioAutenticadoService usuarioAtual) {
        this.colunas = colunas;
        this.usuarioAtual = usuarioAtual;
    }

    public List<ColunaKanbanResponse> listar() {
        Long empresaId = usuarioAtual.exigirUsuarioAtual().empresaId();
        return colunas.findByEmpresaIdOrderByOrdem(empresaId).stream()
            .map(ColunaKanbanResponse::deEntidade)
            .toList();
    }

    @Transactional
    public ColunaKanbanResponse criar(ColunaKanbanRequest requisicao) {
        Long empresaId = usuarioAtual.exigirEditor("Voce nao possui permissao para criar colunas.").empresaId();
        
        List<ColunaKanban> existentes = colunas.findByEmpresaIdOrderByOrdem(empresaId);
        int proximaOrdem = existentes.stream().mapToInt(ColunaKanban::getOrdem).max().orElse(0) + 1;
        
        ColunaKanban coluna = new ColunaKanban();
        coluna.setEmpresaId(empresaId);
        coluna.setNome(requisicao.nome().strip());
        coluna.setOrdem(proximaOrdem);
        coluna.setEssencial(false);
        
        try {
            return ColunaKanbanResponse.deEntidade(colunas.saveAndFlush(coluna));
        } catch (DataIntegrityViolationException e) {
            throw new ExcecaoApi(HttpStatus.CONFLICT, "Ja existe uma coluna com este nome.");
        }
    }

    @Transactional
    public ColunaKanbanResponse renomear(Long id, ColunaKanbanRequest request) {
        Long empresaId = usuarioAtual.exigirEditor("Voce nao possui permissao para alterar colunas.").empresaId();
        ColunaKanban coluna = colunas.findById(id).filter(c -> empresaId.equals(c.getEmpresaId()))
                .orElseThrow(() -> new ExcecaoApi(HttpStatus.NOT_FOUND, "Coluna nao encontrada."));
        if (Boolean.TRUE.equals(coluna.getEssencial()))
            throw new ExcecaoApi(HttpStatus.CONFLICT, "Coluna essencial nao pode ser renomeada.");
        coluna.setNome(request.nome().strip());
        try {
            return ColunaKanbanResponse.deEntidade(colunas.saveAndFlush(coluna));
        } catch (DataIntegrityViolationException e) {
            throw new ExcecaoApi(HttpStatus.CONFLICT, "Ja existe uma coluna com este nome.");
        }
    }

    @Transactional
    public void reordenar(List<Long> ids) {
        Long empresaId = usuarioAtual.exigirEditor("Voce nao possui permissao para alterar colunas.").empresaId();
        List<ColunaKanban> existentes = colunas.findByEmpresaIdOrderByOrdem(empresaId);
        var porId = existentes.stream().collect(java.util.stream.Collectors.toMap(ColunaKanban::getId, c -> c));
        if (ids == null || ids.size() != existentes.size() || new java.util.HashSet<>(ids).size() != ids.size()
                || !porId.keySet().equals(new java.util.HashSet<>(ids)))
            throw new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, "Informe todas as colunas da empresa sem repeticao.");
        for (int i = 0; i < ids.size(); i++) {
            var coluna = porId.get(ids.get(i));
            if (Boolean.TRUE.equals(coluna.getEssencial()) && coluna.getOrdem() != i + 1)
                throw new ExcecaoApi(HttpStatus.CONFLICT, "Posicao de coluna essencial nao pode ser alterada.");
        }
        // Temporary positions avoid the immediate unique (empresa_id, ordem) constraint.
        int temporaria = existentes.stream().mapToInt(ColunaKanban::getOrdem).max().orElse(0) + 1;
        for (var coluna : existentes) coluna.setOrdem(temporaria++);
        colunas.flush();
        for (int i = 0; i < ids.size(); i++) porId.get(ids.get(i)).setOrdem(i + 1);
        colunas.flush();
    }

    @Transactional
    public void excluir(Long id) {
        Long empresaId = usuarioAtual.exigirEditor("Voce nao possui permissao para excluir colunas.").empresaId();
        
        ColunaKanban coluna = colunas.findById(id)
            .orElseThrow(() -> new ExcecaoApi(HttpStatus.NOT_FOUND, "Coluna nao encontrada."));
        
        if (!coluna.getEmpresaId().equals(empresaId))
            throw new ExcecaoApi(HttpStatus.NOT_FOUND, "Coluna nao encontrada.");
        
        if (coluna.getEssencial())
            throw new ExcecaoApi(HttpStatus.CONFLICT, "Coluna essencial nao pode ser excluida.");
        
        ColunaKanban pendente = colunas.findByEmpresaIdOrderByOrdem(empresaId).stream()
            .filter(c -> c.getNome().equals("Pendente") && c.getEssencial())
            .findFirst()
            .orElseThrow(() -> new ExcecaoApi(HttpStatus.INTERNAL_SERVER_ERROR, "Coluna Pendente nao encontrada."));

        colunas.moverServicosParaColuna(id, pendente.getId());
        colunas.delete(coluna);
    }
}

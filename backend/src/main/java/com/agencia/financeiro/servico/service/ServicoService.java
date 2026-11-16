package com.agencia.financeiro.servico.service;

import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.compartilhado.dto.PaginaResponse;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import com.agencia.financeiro.empresa.service.EmpresaService;
import com.agencia.financeiro.servico.dao.ServicoRepository;
import com.agencia.financeiro.servico.dto.ServicoRequest;
import com.agencia.financeiro.servico.dto.ServicoResponse;
import com.agencia.financeiro.servico.model.Servico;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ServicoService {
    private final ServicoRepository servicos;
    private final EmpresaService empresas;
    private final UsuarioAutenticadoService usuarioAtual;

    public ServicoService(ServicoRepository servicos, EmpresaService empresas, UsuarioAutenticadoService usuarioAtual) {
        this.servicos = servicos;
        this.empresas = empresas;
        this.usuarioAtual = usuarioAtual;
    }

    public PaginaResponse<ServicoResponse> listar(String busca, String status, int pagina, int tamanho) {
        UsuarioAutenticado usuario = exigirUsuarioComEmpresa();
        Boolean ativo = switch (status == null ? "todos" : status) {
            case "todos", "all" -> null;
            case "ativo", "active" -> true;
            case "inativo", "inactive" -> false;
            default -> throw new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, "Status de servico invalido.");
        };
        String padrao = busca == null || busca.isBlank() ? null : "%" + busca.strip().toLowerCase(Locale.ROOT) + "%";
        var paginacao = PaginaResponse.solicitar(pagina, tamanho);
        return PaginaResponse.dePagina(servicos.pesquisar(usuario.empresaId(), padrao, ativo, paginacao)
                .map(ServicoResponse::deEntidade));
    }

    public ServicoResponse buscar(Long id) {
        return ServicoResponse.deEntidade(servicos.buscarPorIdEEmpresaId(id, exigirUsuarioComEmpresa().empresaId())
                .orElseThrow(() -> new ExcecaoApi(HttpStatus.NOT_FOUND, "Servico nao encontrado.")));
    }

    @Transactional
    public ServicoResponse criar(ServicoRequest requisicao) {
        UsuarioAutenticado usuario = exigirEditor();
        Servico servico = new Servico();
        servico.setEmpresa(empresas.obterReferencia(usuario.empresaId()));
        aplicarDados(servico, requisicao);
        return salvar(servico);
    }

    @Transactional
    public ServicoResponse atualizar(Long id, ServicoRequest requisicao) {
        Servico servico = buscarParaAtualizacao(id, exigirEditor().empresaId());
        aplicarDados(servico, requisicao);
        return salvar(servico);
    }

    @Transactional
    public ServicoResponse alterarStatus(Long id, boolean ativo) {
        Servico servico = buscarParaAtualizacao(id, exigirEditor().empresaId());
        servico.setAtivo(ativo);
        return salvar(servico);
    }

    private UsuarioAutenticado exigirUsuarioComEmpresa() {
        UsuarioAutenticado usuario = usuarioAtual.exigirUsuarioAtual();
        if (usuario.empresaId() == null) {
            throw new ExcecaoApi(HttpStatus.FORBIDDEN, "Empresa autenticada obrigatoria.");
        }
        return usuario;
    }

    private UsuarioAutenticado exigirEditor() {
        exigirUsuarioComEmpresa();
        return usuarioAtual.exigirEditor("Voce nao possui permissao para alterar servicos.");
    }

    private Servico buscarParaAtualizacao(Long id, Long empresaId) {
        return servicos.buscarParaAtualizacaoPorIdEEmpresaId(id, empresaId)
                .orElseThrow(() -> new ExcecaoApi(HttpStatus.NOT_FOUND, "Servico nao encontrado."));
    }

    private ServicoResponse salvar(Servico servico) {
        try {
            return ServicoResponse.deEntidade(servicos.saveAndFlush(servico));
        } catch (DataIntegrityViolationException excecao) {
            throw new ExcecaoApi(HttpStatus.CONFLICT, "Operacao em conflito com registros existentes ou vinculados.");
        }
    }

    private void aplicarDados(Servico servico, ServicoRequest requisicao) {
        servico.setNome(requisicao.getNome());
        servico.setDescricao(requisicao.getDescricao());
        servico.setPrecoBase(requisicao.getPrecoBase());
        servico.setAtivo(requisicao.getAtivo());
    }
}

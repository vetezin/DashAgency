package com.agencia.financeiro.projeto.service;

import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.cliente.service.ClienteService;
import com.agencia.financeiro.cliente.model.Cliente;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import com.agencia.financeiro.empresa.service.EmpresaService;
import com.agencia.financeiro.projeto.dao.ColunaKanbanRepository;
import com.agencia.financeiro.projeto.dao.ProjetoRepository;
import com.agencia.financeiro.projeto.dto.ProjetoRequest;
import com.agencia.financeiro.projeto.dto.ProjetoResponse;
import com.agencia.financeiro.projeto.enums.StatusProjeto;
import com.agencia.financeiro.projeto.model.Projeto;
import com.agencia.financeiro.projeto.model.ProjetoServico;
import java.util.List;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProjetoService {
    private final ProjetoRepository projetos;
    private final ClienteService clientes;
    private final EmpresaService empresas;
    private final UsuarioAutenticadoService usuarioAtual;
    private final ColunaKanbanRepository colunas;

    private com.agencia.financeiro.servico.dao.ServicoRepository servicos;

    public ProjetoService(ProjetoRepository projetos, ClienteService clientes,
                          EmpresaService empresas, UsuarioAutenticadoService usuarioAtual) {
        this(projetos, clientes, empresas, usuarioAtual, null);
    }

    public ProjetoService(ProjetoRepository projetos, ClienteService clientes,
                          EmpresaService empresas, UsuarioAutenticadoService usuarioAtual,
                          ColunaKanbanRepository colunas) {
        this.projetos = projetos;
        this.clientes = clientes;
        this.empresas = empresas;
        this.usuarioAtual = usuarioAtual;
        this.colunas = colunas;
    }

    @org.springframework.beans.factory.annotation.Autowired
    public ProjetoService(ProjetoRepository projetos, ClienteService clientes,
            EmpresaService empresas, UsuarioAutenticadoService usuarioAtual,
            ColunaKanbanRepository colunas, com.agencia.financeiro.servico.dao.ServicoRepository servicos) {
        this(projetos, clientes, empresas, usuarioAtual, colunas);
        this.servicos = servicos;
    }

    public List<com.agencia.financeiro.projeto.dto.ProjetoServicoResponse> listarServicos(Long id) {
        return buscarEntidade(id, usuarioAtual.exigirUsuarioAtual().empresaId()).getServicos().stream()
                .map(com.agencia.financeiro.projeto.dto.ProjetoServicoResponse::deEntidade).toList();
    }

    @Transactional
    public void adicionarServico(Long id, Long servicoId, java.math.BigDecimal quantidade) {
        validarQuantidade(quantidade);
        Long empresaId = exigirEditor().empresaId();
        Projeto projeto = buscarParaAtualizacao(id, empresaId);
        var catalogo = servicos.buscarPorIdEEmpresaId(servicoId, empresaId)
                .filter(com.agencia.financeiro.servico.model.Servico::isAtivo)
                .orElseThrow(() -> new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, "Servico ativo nao encontrado nesta empresa."));
        var pendente = colunas.findByEmpresaIdOrderByOrdem(empresaId).stream()
                .filter(c -> Boolean.TRUE.equals(c.getEssencial()) && c.getOrdem() == 1).findFirst()
                .orElseThrow(() -> new ExcecaoApi(HttpStatus.CONFLICT, "Coluna Pendente nao encontrada."));
        ProjetoServico item = new ProjetoServico();
        item.setEmpresa(projeto.getEmpresa()); item.setProjeto(projeto); item.setServico(catalogo);
        item.setDescricao(catalogo.getNome()); item.setQuantidade(quantidade); item.setValorUnitario(catalogo.getPrecoBase());
        item.setOrdem(projeto.getServicos().stream().mapToInt(ProjetoServico::getOrdem).max().orElse(0) + 1);
        item.setColuna(pendente); item.setOrdemNaColuna(item.getOrdem());
        projeto.getServicos().add(item);
        recalcularReceitaPrevista(projeto);
        projetos.saveAndFlush(projeto);
    }

    private void validarQuantidade(java.math.BigDecimal quantidade) {
        if (quantidade == null || quantidade.signum() <= 0 || quantidade.scale() > 3
                || quantidade.compareTo(new java.math.BigDecimal("999999999.999")) > 0)
            throw new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, "Quantidade invalida.");
    }

    private ProjetoServico buscarItem(Projeto projeto, Long id) {
        return projeto.getServicos().stream().filter(s -> s.getId().equals(id)).findFirst()
                .orElseThrow(() -> new ExcecaoApi(HttpStatus.NOT_FOUND, "Servico nao encontrado no projeto."));
    }

    public List<ProjetoResponse> listar(String busca, String status) {
        UsuarioAutenticado usuarioAutenticado = usuarioAtual.exigirUsuarioAtual();
        String padrao = busca == null || busca.isEmpty() ? null : "%" + busca.strip().toLowerCase(Locale.ROOT) + "%";
        StatusProjeto filtroStatus = ("all".equals(status) || "todos".equals(status)) ? null : StatusProjeto.deValorExterno(status);
        return projetos.pesquisar(usuarioAutenticado.empresaId(), padrao, filtroStatus).stream().map(ProjetoResponse::deEntidade).toList();
    }
    public com.agencia.financeiro.compartilhado.dto.PaginaResponse<ProjetoResponse> listar(String busca, String status, int pagina, int tamanho) {
        UsuarioAutenticado usuarioAutenticado = usuarioAtual.exigirUsuarioAtual();
        String padrao = busca == null || busca.isEmpty() ? null : "%" + busca.strip().toLowerCase(Locale.ROOT) + "%";
        StatusProjeto filtroStatus = ("all".equals(status) || "todos".equals(status)) ? null : StatusProjeto.deValorExterno(status);
        var paginacao = com.agencia.financeiro.compartilhado.dto.PaginaResponse.solicitar(pagina, tamanho);
        return com.agencia.financeiro.compartilhado.dto.PaginaResponse.dePagina(projetos.pesquisar(usuarioAutenticado.empresaId(), padrao, filtroStatus, paginacao).map(ProjetoResponse::deEntidade));
    }


    public ProjetoResponse buscar(Long id) {
        return ProjetoResponse.deEntidade(buscarEntidade(id, usuarioAtual.exigirUsuarioAtual().empresaId()));
    }

    @Transactional
    public ProjetoResponse criar(ProjetoRequest requisicao) {
        UsuarioAutenticado usuarioAutenticado = usuarioAtual.exigirUsuarioAtual();
        Projeto projeto = new Projeto();
        projeto.setEmpresa(empresas.obterReferencia(usuarioAutenticado.empresaId()));
        aplicarDados(projeto, requisicao, usuarioAutenticado.empresaId(), true);
        return salvar(projeto);
    }

    @Transactional
    public ProjetoResponse atualizar(Long id, ProjetoRequest requisicao) {
        UsuarioAutenticado usuarioAutenticado = exigirEditor();
        Projeto projeto = buscarParaAtualizacao(id, usuarioAutenticado.empresaId());
        aplicarDados(projeto, requisicao, usuarioAutenticado.empresaId(), false);
        return salvar(projeto);
    }

    @Transactional
    public ProjetoResponse alterarStatus(Long id, StatusProjeto status) {
        return alterarStatus(id, status, null);
    }

    @Transactional
    public ProjetoResponse alterarStatus(Long id, StatusProjeto status, String motivo) {
        Projeto projeto = buscarParaAtualizacao(id, exigirEditor().empresaId());
        aplicarStatus(projeto, status, motivo);
        return salvar(projeto);
    }

    private void aplicarStatus(Projeto projeto, StatusProjeto status, String motivo) {
        if (projeto.getStatus() == StatusProjeto.CANCELADO && status != StatusProjeto.CANCELADO)
            throw new ExcecaoApi(HttpStatus.CONFLICT, "Projeto cancelado nao pode ser reaberto.");
        if (status == null) throw new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, "Status obrigatorio.");
        if (status == StatusProjeto.CANCELADO) {
            String normalizado = motivo == null ? null : motivo.strip();
            if (normalizado == null || normalizado.length() < 50)
                throw new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, "Motivo de cancelamento deve ter ao menos 50 caracteres.");
            projeto.setMotivoCancelamento(normalizado);
        }
        projeto.setStatus(status);
    }

    @Transactional
    public void excluir(Long id) {
        Projeto projeto = buscarParaAtualizacao(id, exigirEditor().empresaId());
        if (projeto.getOrcamento() != null)
            throw new ExcecaoApi(HttpStatus.CONFLICT, "Projeto convertido de orcamento nao pode ser excluido.");
        try {
            projetos.delete(projeto);
            projetos.flush();
        } catch (DataIntegrityViolationException excecao) {
            throw new ExcecaoApi(HttpStatus.CONFLICT,
                    "Este projeto possui lancamentos vinculados e nao pode ser excluido.");
        }
    }

    public Projeto validarVinculoFinanceiro(Long id, Long empresaId) {
        Projeto projeto = projetos.buscarPorIdEEmpresaId(id, empresaId)
                .orElseThrow(() -> new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY,
                        "Projeto nao encontrado nesta empresa."));
        if (projeto.getCliente() == null
                || !empresaId.equals(projeto.getCliente().getEmpresa().getId())) {
            throw new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, "Projeto nao encontrado nesta empresa.");
        }
        return projeto;
    }

    private UsuarioAutenticado exigirEditor() {
        return usuarioAtual.exigirEditor("Voce nao possui permissao para alterar projetos.");
    }

    private Projeto buscarEntidade(Long id, Long empresaId) {
        return projetos.buscarPorIdEEmpresaId(id, empresaId)
                .orElseThrow(() -> new ExcecaoApi(HttpStatus.NOT_FOUND, "Projeto nao encontrado."));
    }

    private Projeto buscarParaAtualizacao(Long id, Long empresaId) {
        return projetos.buscarParaAtualizacaoPorIdEEmpresaId(id, empresaId)
                .orElseThrow(() -> new ExcecaoApi(HttpStatus.NOT_FOUND, "Projeto nao encontrado."));
    }

    private ProjetoResponse salvar(Projeto projeto) {
        try {
            return ProjetoResponse.deEntidade(projetos.saveAndFlush(projeto));
        } catch (DataIntegrityViolationException excecao) {
            throw new ExcecaoApi(HttpStatus.CONFLICT, "Ja existe um projeto com este nome nesta empresa.");
        }
    }

    private void aplicarDados(Projeto projeto, ProjetoRequest requisicao, Long empresaId, boolean novo) {
        if (projeto.getOrcamento() != null && !java.util.Objects.equals(projeto.getCliente().getId(), requisicao.getClienteId()))
            throw new ExcecaoApi(HttpStatus.CONFLICT, "Cliente do projeto convertido nao pode ser alterado.");
        Cliente cliente = clientes.validarVinculo(requisicao.getClienteId(), empresaId);
        if (novo) projeto.setStatus(StatusProjeto.PLANEJADO);
        else aplicarStatus(projeto, requisicao.getStatus(), requisicao.getMotivoCancelamento());
        projeto.setCliente(cliente);
        projeto.setNome(requisicao.getNome());
        if (projeto.getOrcamento() == null) projeto.setReceitaPrevista(requisicao.getReceitaPrevista());
        projeto.setCustoPrevisto(requisicao.getCustoPrevisto());
        projeto.setDescricao(requisicao.getDescricao());
    }

    @Transactional
    public void removerServico(Long projetoId, Long servicoId) {
        Projeto projeto = buscarParaAtualizacao(projetoId, exigirEditor().empresaId());
        if (projeto.getServicos().size() <= 1)
            throw new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, "Projeto deve ter ao menos 1 servico.");
        projeto.getServicos().remove(buscarItem(projeto, servicoId));
        recalcularReceitaPrevista(projeto);
        projetos.saveAndFlush(projeto);
    }

    @Transactional
    public void atualizarQuantidadeServico(Long projetoId, Long servicoId, java.math.BigDecimal quantidade) {
        validarQuantidade(quantidade);
        Projeto projeto = buscarParaAtualizacao(projetoId, exigirEditor().empresaId());
        ProjetoServico servico = projeto.getServicos().stream()
            .filter(s -> s.getId().equals(servicoId))
            .findFirst()
            .orElseThrow(() -> new ExcecaoApi(HttpStatus.NOT_FOUND, "Servico nao encontrado no projeto."));
        servico.setQuantidade(quantidade);
        recalcularReceitaPrevista(projeto);
        projetos.saveAndFlush(projeto);
    }

    @Transactional
    public void moverServicoParaColuna(Long projetoId, Long servicoId, Long colunaId) {
        Projeto projeto = buscarParaAtualizacao(projetoId, exigirEditor().empresaId());
        ProjetoServico servico = projeto.getServicos().stream()
            .filter(s -> s.getId().equals(servicoId))
            .findFirst()
            .orElseThrow(() -> new ExcecaoApi(HttpStatus.NOT_FOUND, "Servico nao encontrado no projeto."));
        
        com.agencia.financeiro.projeto.model.ColunaKanban coluna = colunas.findById(colunaId)
            .orElseThrow(() -> new ExcecaoApi(HttpStatus.NOT_FOUND, "Coluna nao encontrada."));
        
        if (!coluna.getEmpresaId().equals(projeto.getEmpresa().getId()))
            throw new ExcecaoApi(HttpStatus.CONFLICT, "Coluna nao pertence a esta empresa.");
        
        servico.setColuna(coluna);
        projetos.saveAndFlush(projeto);
    }

    private void recalcularReceitaPrevista(Projeto projeto) {
        if (projeto.getOrcamento() == null || projeto.getValorNegociado() == null) return;
        java.math.BigDecimal somaSnapshot = projeto.getOrcamento().getServicos().stream()
            .map(s -> s.getQuantidade().multiply(s.getValorUnitario()))
            .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
        java.math.BigDecimal somaAtual = projeto.getServicos().stream()
            .map(ProjetoServico::getSubtotal)
            .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
        projeto.setReceitaPrevista(projeto.getValorNegociado().add(somaAtual.subtract(somaSnapshot)));
    }
}

package com.agencia.financeiro.orcamento.service;

import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import com.agencia.financeiro.empresa.service.EmpresaService;
import com.agencia.financeiro.orcamento.dao.OrcamentoRepository;
import com.agencia.financeiro.orcamento.dto.OrcamentoRequest;
import com.agencia.financeiro.orcamento.dto.OrcamentoResponse;
import com.agencia.financeiro.orcamento.enums.OrcamentoStatus;
import com.agencia.financeiro.orcamento.model.Orcamento;
import com.agencia.financeiro.receita.dao.ReceitaRepository;
import java.time.LocalDate;
import java.util.Objects;
import java.util.List;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class OrcamentoService {
    private final OrcamentoRepository orcamentos;
    private final ReceitaRepository receitas;
    private final com.agencia.financeiro.servico.dao.ServicoRepository servicos;
    private final EmpresaService empresas;
    private final UsuarioAutenticadoService usuarioAtual;
    private com.agencia.financeiro.cliente.service.ClienteService clientes;
    private com.agencia.financeiro.projeto.dao.ProjetoRepository projetos;
    private com.agencia.financeiro.projeto.dao.ColunaKanbanRepository colunas;

    @org.springframework.beans.factory.annotation.Autowired
    public OrcamentoService(OrcamentoRepository orcamentos, EmpresaService empresas,
            UsuarioAutenticadoService usuarioAtual, ReceitaRepository receitas,
            com.agencia.financeiro.servico.dao.ServicoRepository servicos,
            com.agencia.financeiro.cliente.service.ClienteService clientes,
            com.agencia.financeiro.projeto.dao.ProjetoRepository projetos,
            com.agencia.financeiro.projeto.dao.ColunaKanbanRepository colunas) {
        this.servicos = servicos;
        this.orcamentos = orcamentos;
        this.receitas = receitas;
        this.empresas = empresas;
        this.usuarioAtual = usuarioAtual;
        this.clientes = clientes;
        this.projetos = projetos;
        this.colunas = colunas;
    }
    
    public OrcamentoService(OrcamentoRepository orcamentos, EmpresaService empresas,
            UsuarioAutenticadoService usuarioAtual, ReceitaRepository receitas,
            com.agencia.financeiro.servico.dao.ServicoRepository servicos,
            com.agencia.financeiro.cliente.service.ClienteService clientes,
            com.agencia.financeiro.projeto.dao.ProjetoRepository projetos) {
        this(orcamentos, empresas, usuarioAtual, receitas, servicos, clientes, projetos, null);
    }

    public OrcamentoService(OrcamentoRepository orcamentos, EmpresaService empresas,
            UsuarioAutenticadoService usuarioAtual, ReceitaRepository receitas) {
        this(orcamentos, empresas, usuarioAtual, receitas, null);
    }

    public OrcamentoService(OrcamentoRepository orcamentos, EmpresaService empresas,
            UsuarioAutenticadoService usuarioAtual, ReceitaRepository receitas,
            com.agencia.financeiro.servico.dao.ServicoRepository servicos) {
        this.servicos = servicos;
        this.orcamentos = orcamentos;
        this.receitas = receitas;
        this.empresas = empresas;
        this.usuarioAtual = usuarioAtual;
    }

    public List<OrcamentoResponse> listar(String busca, String status, LocalDate dataInicio,
            LocalDate dataFim, Long empresaId) {
        UsuarioAutenticado usuarioAutenticado = usuarioAtual.exigirUsuarioAtual();
        validarEmpresa(empresaId != null, empresaId, usuarioAutenticado.empresaId());
        if (dataInicio != null && dataFim != null && dataFim.isBefore(dataInicio)) {
            throw new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, "Periodo de emissao invalido.");
        }
        String padrao = busca == null || busca.isEmpty() ? null : "%" + busca.strip().toLowerCase(Locale.ROOT) + "%";
        OrcamentoStatus statusEnum = ("all".equals(status) || "todos".equals(status)) ? null : OrcamentoStatus.deValorExterno(status);
        return orcamentos.pesquisar(usuarioAutenticado.empresaId(), padrao, statusEnum, dataInicio, dataFim)
                .stream().map(o -> OrcamentoResponse.deEntidade(o, false)).toList();
    }
    public com.agencia.financeiro.compartilhado.dto.PaginaResponse<OrcamentoResponse> listar(String busca, String status, LocalDate dataInicio,
            LocalDate dataFim, Long empresaId, int pagina, int tamanho) {
        UsuarioAutenticado usuarioAutenticado = usuarioAtual.exigirUsuarioAtual();
        validarEmpresa(empresaId != null, empresaId, usuarioAutenticado.empresaId());
        if (dataInicio != null && dataFim != null && dataFim.isBefore(dataInicio)) {
            throw new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, "Periodo de emissao invalido.");
        }
        String padrao = busca == null || busca.isEmpty() ? null : "%" + busca.strip().toLowerCase(Locale.ROOT) + "%";
        OrcamentoStatus statusEnum = ("all".equals(status) || "todos".equals(status)) ? null : OrcamentoStatus.deValorExterno(status);
        var paginacao = com.agencia.financeiro.compartilhado.dto.PaginaResponse.solicitar(pagina, tamanho);
        java.util.Map<String, java.math.BigDecimal> totais = new java.util.LinkedHashMap<>();
        totais.put("total", orcamentos.somarFiltrado(usuarioAutenticado.empresaId(), padrao, statusEnum, dataInicio, dataFim));
        return com.agencia.financeiro.compartilhado.dto.PaginaResponse.dePagina(orcamentos.pesquisar(usuarioAutenticado.empresaId(), padrao, statusEnum, dataInicio, dataFim, paginacao).map(o -> OrcamentoResponse.deEntidade(o, false)), totais);
    }


    public OrcamentoResponse buscar(Long id) {
        return montarResposta(buscarEntidade(id, usuarioAtual.exigirUsuarioAtual().empresaId()));
    }

    @Transactional
    public OrcamentoResponse criar(OrcamentoRequest requisicao) {
        UsuarioAutenticado usuarioAutenticado = exigirEditor();
        validarEmpresa(requisicao.isEmpresaInformada(), requisicao.getEmpresaId(), usuarioAutenticado.empresaId());
        Orcamento orcamento = new Orcamento();
        orcamento.setEmpresa(empresas.obterReferencia(usuarioAutenticado.empresaId()));
        validarEditavel(orcamento);
        validarCliente(orcamento, requisicao);
        aplicarComposicao(orcamento, requisicao);
        aplicarDados(orcamento, requisicao);
        return salvar(orcamento);
    }

    @Transactional
    public OrcamentoResponse atualizar(Long id, OrcamentoRequest requisicao) {
        UsuarioAutenticado usuarioAutenticado = exigirEditor();
        validarEmpresa(requisicao.isEmpresaInformada(), requisicao.getEmpresaId(), usuarioAutenticado.empresaId());
        Orcamento orcamento = buscarParaAtualizacao(id, usuarioAutenticado.empresaId());
        validarEditavel(orcamento);
        validarCliente(orcamento, requisicao);
        aplicarComposicao(orcamento, requisicao);
        aplicarDados(orcamento, requisicao);
        return salvar(orcamento);
    }

    @Transactional
    public OrcamentoResponse alterarStatus(Long id, OrcamentoStatus status) {
        Orcamento orcamento = buscarParaAtualizacao(id, exigirEditor().empresaId());
        validarEditavel(orcamento);
        validarTransicao(orcamento.getStatus(), status);
        orcamento.setStatus(status);
        return salvar(orcamento);
    }

    @Transactional
    public void excluir(Long id) {
        Orcamento orcamento = buscarParaAtualizacao(id, exigirEditor().empresaId());
        validarEditavel(orcamento);
        if (receitas.existsByOrcamentoIdAndEmpresaId(id, orcamento.getEmpresa().getId())) {
            throw exclusaoComVinculo();
        }
        try {
            orcamentos.delete(orcamento);
            orcamentos.flush();
        } catch (DataIntegrityViolationException excecao) {
            throw exclusaoComVinculo();
        }
    }

    private ExcecaoApi exclusaoComVinculo() {
        return new ExcecaoApi(HttpStatus.CONFLICT,
                "Este orcamento possui receitas ou parcelas vinculadas e nao pode ser excluido.");
    }

    private UsuarioAutenticado exigirEditor() {
        return usuarioAtual.exigirEditor("Voce nao possui permissao para alterar orcamentos.");
    }

    private Orcamento buscarEntidade(Long id, Long empresaId) {
        return orcamentos.buscarPorIdEEmpresaId(id, empresaId)
                .orElseThrow(() -> new ExcecaoApi(HttpStatus.NOT_FOUND, "Orcamento nao encontrado."));
    }

    private Orcamento buscarParaAtualizacao(Long id, Long empresaId) {
        return orcamentos.buscarParaAtualizacaoPorIdEEmpresaId(id, empresaId)
                .orElseThrow(() -> new ExcecaoApi(HttpStatus.NOT_FOUND, "Orcamento nao encontrado."));
    }

    private OrcamentoResponse salvar(Orcamento orcamento) {
        try {
            return montarResposta(orcamentos.saveAndFlush(orcamento));
        } catch (DataIntegrityViolationException excecao) {
            throw new ExcecaoApi(HttpStatus.CONFLICT,
                    "Operacao em conflito com registros existentes ou vinculados.");
        }
    }

    private OrcamentoResponse montarResposta(Orcamento orcamento) {
        return OrcamentoResponse.deEntidade(orcamento);
    }

    private void aplicarComposicao(Orcamento orcamento, OrcamentoRequest requisicao) {
        if (requisicao.isStatusInformado()) validarTransicao(orcamento.getStatus(), requisicao.getStatus());
        var atuais = orcamento.getServicos();
        boolean novo = orcamento.getId() == null;
        if (requisicao.isServicosInformados() && requisicao.getServicos() == null) throw composicaoInvalida();
        if (!requisicao.isServicosInformados() || requisicao.getServicos().isEmpty()) {
            if (novo || (requisicao.isServicosInformados() && !atuais.isEmpty())) throw composicaoInvalida();
            var total = atuais.isEmpty() ? orcamento.getValorSugerido() : atuais.stream()
                    .map(com.agencia.financeiro.orcamento.model.OrcamentoServico::getSubtotal)
                    .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
            validarTotal(total);
            orcamento.setValorSugerido(total);
            return;
        }
        var pedidos = requisicao.getServicos();
        var historico = new java.util.HashMap<Long, com.agencia.financeiro.orcamento.model.OrcamentoServico>();
        for (var linha : atuais) if (linha.getId() != null) historico.put(linha.getId(), linha);
        var usados = new java.util.HashSet<Long>();
        var ids = new java.util.TreeSet<Long>();
        var total = java.math.BigDecimal.ZERO;
        for (var pedido : pedidos) {
            if (pedido == null || pedido.getServicoId() == null || pedido.getServicoId() <= 0
                    || pedido.getDescricao() == null || pedido.getDescricao().length() < 2 || pedido.getDescricao().length() > 200
                    || pedido.getQuantidade() == null || pedido.getQuantidade().signum() <= 0
                    || pedido.getQuantidade().scale() > 3 || pedido.getQuantidade().compareTo(new java.math.BigDecimal("999999999.999")) > 0
                    || pedido.getValorUnitario() == null || pedido.getValorUnitario().signum() < 0
                    || pedido.getValorUnitario().scale() > 2 || pedido.getValorUnitario().compareTo(new java.math.BigDecimal("9999999999.99")) > 0)
                throw composicaoInvalida();
            if (pedido.getId() != null) {
                var anterior = historico.get(pedido.getId());
                if (anterior == null || !usados.add(pedido.getId())
                        || !Objects.equals(anterior.getServico().getId(), pedido.getServicoId())) throw composicaoInvalida();
            }
            ids.add(pedido.getServicoId());
            total = total.add(pedido.getQuantidade().multiply(pedido.getValorUnitario())
                    .setScale(2, java.math.RoundingMode.HALF_UP));
        }
        validarTotal(total);
        // Sempre orcamento primeiro, depois catalogo em id crescente; desativacao bloqueia somente catalogo.
        var catalogo = new java.util.HashMap<Long, com.agencia.financeiro.servico.model.Servico>();
        for (var id : ids) catalogo.put(id, servicos.buscarParaAtualizacaoPorIdEEmpresaId(id, orcamento.getEmpresa().getId())
                .orElseThrow(() -> new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, "Servico nao encontrado nesta empresa.")));
        for (var pedido : pedidos) if (pedido.getId() == null && !catalogo.get(pedido.getServicoId()).isAtivo())
            throw new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, "Servico inativo nao pode ser acrescentado.");

        if (!atuais.isEmpty()) {
            int temporaria = atuais.stream().mapToInt(com.agencia.financeiro.orcamento.model.OrcamentoServico::getOrdem).max().orElse(0) + 1;
            atuais.removeIf(linha -> !usados.contains(linha.getId()));
            for (var linha : atuais) linha.setOrdem(temporaria++);
            // Libera ordens finais antes de INSERT/UPDATE, sem quebrar UNIQUE durante reorder.
            try {
                orcamentos.flush();
            } catch (DataIntegrityViolationException excecao) {
                throw new ExcecaoApi(HttpStatus.CONFLICT, "Operacao em conflito com registros existentes ou vinculados.");
            }
        }
        var novas = new java.util.ArrayList<com.agencia.financeiro.orcamento.model.OrcamentoServico>();
        for (var pedido : pedidos) {
            var linha = pedido.getId() == null ? new com.agencia.financeiro.orcamento.model.OrcamentoServico() : historico.get(pedido.getId());
            linha.setEmpresa(orcamento.getEmpresa()); linha.setOrcamento(orcamento);
            linha.setServico(catalogo.get(pedido.getServicoId())); linha.setDescricao(pedido.getDescricao());
            linha.setQuantidade(pedido.getQuantidade()); linha.setValorUnitario(pedido.getValorUnitario());
            linha.setOrdem(novas.size()); novas.add(linha);
        }
        atuais.clear(); atuais.addAll(novas);
        orcamento.setValorSugerido(total);
    }

    private ExcecaoApi composicaoInvalida() {
        return new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, "Composicao de servicos invalida.");
    }

    private void validarTotal(java.math.BigDecimal total) {
        if (total == null || total.scale() > 2 || total.compareTo(new java.math.BigDecimal("0.01")) < 0
                || total.compareTo(new java.math.BigDecimal("9999999999.99")) > 0) throw composicaoInvalida();
    }

    private void aplicarDados(Orcamento orcamento, OrcamentoRequest requisicao) {
        if (requisicao.isStatusInformado()) {
            validarTransicao(orcamento.getStatus(), requisicao.getStatus());
            orcamento.setStatus(requisicao.getStatus());
        }
        orcamento.setDescricao(requisicao.getDescricao());
        // Total ja validado e calculado junto da composicao.
        orcamento.setDataEmissao(requisicao.getDataEmissao());
        var valorFinal = requisicao.getValorFinal() == null ? orcamento.getValorSugerido() : requisicao.getValorFinal();
        validarTotal(valorFinal);
        orcamento.setValorFinal(valorFinal);
    }

    private void validarEmpresa(boolean informada, Long empresaId, Long empresaAutenticada) {
        if (empresaAutenticada == null) {
            throw new ExcecaoApi(HttpStatus.FORBIDDEN, "Empresa obrigatoria na sessao.");
        }
        if (informada && !Objects.equals(empresaId, empresaAutenticada)) {
            throw new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, "Empresa deve corresponder ao usuario autenticado.");
        }
    }

    private void validarEditavel(Orcamento orcamento) {
        if (orcamento.getStatus() == OrcamentoStatus.APROVADO)
            throw new ExcecaoApi(HttpStatus.CONFLICT, "Orcamento aprovado e imutavel.");
    }

    private void validarCliente(Orcamento orcamento, OrcamentoRequest requisicao) {
        if (requisicao.getClienteId() == null)
            throw new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, "Cliente obrigatorio.");
        orcamento.setCliente(clientes.validarVinculo(requisicao.getClienteId(), orcamento.getEmpresa().getId()));
    }

    @Transactional
    public com.agencia.financeiro.projeto.dto.ProjetoResponse aprovar(Long id,
            com.agencia.financeiro.orcamento.dto.AprovacaoOrcamentoRequest requisicao) {
        var usuario = exigirEditor();
        var orcamento = buscarParaAtualizacao(id, usuario.empresaId());
        if (orcamento.getStatus() != OrcamentoStatus.PENDENTE)
            throw new ExcecaoApi(HttpStatus.CONFLICT, "Somente orcamento pendente pode ser aprovado diretamente.");
        var resposta = criarProjeto(orcamento,
                new com.agencia.financeiro.projeto.dto.ConversaoOrcamentoRequest(requisicao.nome(), requisicao.descricao()),
                requisicao.valorFinal());
        orcamento.setValorFinal(requisicao.valorFinal());
        orcamento.setStatus(OrcamentoStatus.APROVADO);
        return resposta;
    }

    @Transactional
    public com.agencia.financeiro.projeto.dto.ProjetoResponse converter(Long id,
            com.agencia.financeiro.projeto.dto.ConversaoOrcamentoRequest requisicao) {
        var usuario = usuarioAtual.exigirUsuarioAtual();
        var orcamento = buscarParaAtualizacao(id, usuario.empresaId());
        if (orcamento.getStatus() != OrcamentoStatus.APROVADO)
            throw new ExcecaoApi(HttpStatus.CONFLICT, "Somente orcamento aprovado pode gerar projeto.");
        return criarProjeto(orcamento, requisicao, orcamento.getValorFinal());
    }

    private com.agencia.financeiro.projeto.dto.ProjetoResponse criarProjeto(Orcamento orcamento,
            com.agencia.financeiro.projeto.dto.ConversaoOrcamentoRequest requisicao, java.math.BigDecimal valorFinal) {
        var empresaId = orcamento.getEmpresa().getId();
        if (orcamento.getProjeto() != null || projetos.existsByOrcamentoIdAndEmpresaId(orcamento.getId(), empresaId))
            throw new ExcecaoApi(HttpStatus.CONFLICT, "Orcamento ja convertido em projeto.");
        var cliente = clientes.validarVinculo(orcamento.getCliente().getId(), empresaId);
        validarTotal(valorFinal);
        if (requisicao.nome() == null || requisicao.nome().length() < 2 || requisicao.nome().length() > 120
                || requisicao.descricao() != null && requisicao.descricao().length() > 2000)
            throw new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, "Dados do projeto invalidos.");
        var projeto = new com.agencia.financeiro.projeto.model.Projeto();
        projeto.setEmpresa(orcamento.getEmpresa()); projeto.setCliente(cliente); projeto.setOrcamento(orcamento);
        projeto.setNome(requisicao.nome()); projeto.setDescricao(requisicao.descricao());
        projeto.setStatus(com.agencia.financeiro.projeto.enums.StatusProjeto.ATIVO);
        projeto.setReceitaPrevista(valorFinal);
        projeto.setValorNegociado(valorFinal);
        
        com.agencia.financeiro.projeto.model.ColunaKanban colunaPendente = null;
        if (colunas != null) {
            colunaPendente = colunas.findByEmpresaIdOrderByOrdem(empresaId).stream()
                .filter(c -> c.getNome().equals("Pendente") && c.getEssencial())
                .findFirst()
                .orElseThrow(() -> new ExcecaoApi(HttpStatus.INTERNAL_SERVER_ERROR, "Coluna Pendente nao encontrada."));
        }

        for (var item : orcamento.getServicos()) {
            var copia = new com.agencia.financeiro.projeto.model.ProjetoServico();
            copia.setEmpresa(projeto.getEmpresa()); copia.setProjeto(projeto); copia.setServico(item.getServico());
            copia.setDescricao(item.getDescricao()); copia.setQuantidade(item.getQuantidade());
            copia.setValorUnitario(item.getValorUnitario()); copia.setOrdem(item.getOrdem());
            copia.setColuna(colunaPendente);
            copia.setOrdemNaColuna(item.getOrdem());
            projeto.getServicos().add(copia);
        }
        try {
            var salvo = projetos.saveAndFlush(projeto);
            orcamento.setProjeto(salvo);
            return com.agencia.financeiro.projeto.dto.ProjetoResponse.deEntidade(salvo);
        } catch (DataIntegrityViolationException excecao) {
            throw new ExcecaoApi(HttpStatus.CONFLICT, "Orcamento ja convertido ou projeto em conflito.");
        }
    }

    private void validarTransicao(OrcamentoStatus atual, OrcamentoStatus destino) {
        if (destino == null) {
            throw new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, "Status obrigatorio.");
        }
        if (atual == OrcamentoStatus.APROVADO)
            throw new ExcecaoApi(HttpStatus.CONFLICT, "Orcamento aprovado e imutavel.");
    }
}
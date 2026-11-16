package com.agencia.financeiro.receita.service;

import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.categoria.service.CategoriaService;
import com.agencia.financeiro.categoria.enums.TipoCategoria;
import com.agencia.financeiro.categoria.model.Categoria;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import com.agencia.financeiro.compartilhado.service.CalculadoraParcelamento;
import com.agencia.financeiro.orcamento.dao.OrcamentoRepository;
import com.agencia.financeiro.projeto.service.ProjetoService;
import com.agencia.financeiro.projeto.model.Projeto;
import com.agencia.financeiro.receita.dao.ReceitaRepository;
import com.agencia.financeiro.receita.dto.AtualizacaoReceitaRequest;
import com.agencia.financeiro.receita.dto.CadastroReceitaRequest;
import com.agencia.financeiro.receita.dto.ReceitaResponse;
import com.agencia.financeiro.receita.enums.StatusReceita;
import com.agencia.financeiro.receita.model.Receita;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReceitaService {
    private final ReceitaRepository repositorio;
    private final OrcamentoRepository orcamentos;
    private final ProjetoService projetos;
    private final CategoriaService categorias;
    private final UsuarioAutenticadoService usuarioAtual;

    public ReceitaService(ReceitaRepository repositorio, ProjetoService projetos,
            CategoriaService categorias, UsuarioAutenticadoService usuarioAtual,
            OrcamentoRepository orcamentos) {
        this.repositorio = repositorio;
        this.orcamentos = orcamentos;
        this.projetos = projetos;
        this.categorias = categorias;
        this.usuarioAtual = usuarioAtual;
    }

    public List<ReceitaResponse> listar(String busca, String status, Long projetoId, Long categoriaId) {
        UsuarioAutenticado usuarioAutenticado = usuarioAtual.exigirUsuarioAtual();
        StatusReceita filtroStatus = ("all".equals(status) || "todos".equals(status)) ? null : StatusReceita.deValorExterno(status);
        return repositorio.pesquisar(usuarioAutenticado.empresaId(), busca == null ? "" : busca.strip(),
                filtroStatus, projetoId, categoriaId).stream().map(ReceitaResponse::deEntidade).toList();
    }
    public com.agencia.financeiro.compartilhado.dto.PaginaResponse<ReceitaResponse> listar(String busca, String status, Long projetoId, Long categoriaId, int pagina, int tamanho) {
        UsuarioAutenticado usuarioAutenticado = usuarioAtual.exigirUsuarioAtual();
        StatusReceita filtroStatus = ("all".equals(status) || "todos".equals(status)) ? null : StatusReceita.deValorExterno(status);
        var paginacao = com.agencia.financeiro.compartilhado.dto.PaginaResponse.solicitar(pagina, tamanho);
        java.util.Map<String, java.math.BigDecimal> totais = new java.util.LinkedHashMap<>();
        totais.put("total", repositorio.somarFiltrado(usuarioAutenticado.empresaId(), busca == null ? "" : busca.strip(),
                filtroStatus, projetoId, categoriaId));
        totais.put("recebido", filtroStatus == null || filtroStatus == StatusReceita.RECEBIDA ? repositorio.somarFiltrado(usuarioAutenticado.empresaId(), busca == null ? "" : busca.strip(),
                StatusReceita.RECEBIDA, projetoId, categoriaId) : java.math.BigDecimal.ZERO);
        totais.put("pendente", filtroStatus == null || filtroStatus == StatusReceita.PENDENTE ? repositorio.somarFiltrado(usuarioAutenticado.empresaId(), busca == null ? "" : busca.strip(),
                StatusReceita.PENDENTE, projetoId, categoriaId) : java.math.BigDecimal.ZERO);
        totais.put("cancelado", filtroStatus == null || filtroStatus == StatusReceita.CANCELADA ? repositorio.somarFiltrado(usuarioAutenticado.empresaId(), busca == null ? "" : busca.strip(),
                StatusReceita.CANCELADA, projetoId, categoriaId) : java.math.BigDecimal.ZERO);
        return com.agencia.financeiro.compartilhado.dto.PaginaResponse.dePagina(repositorio.pesquisar(usuarioAutenticado.empresaId(), busca == null ? "" : busca.strip(),
                filtroStatus, projetoId, categoriaId, paginacao).map(ReceitaResponse::deEntidade), totais);
    }


    public ReceitaResponse buscar(Long id) {
        return ReceitaResponse.deEntidade(buscarEntidade(id, usuarioAtual.exigirUsuarioAtual().empresaId()));
    }

    @Transactional
    public List<ReceitaResponse> criar(CadastroReceitaRequest requisicao) {
        UsuarioAutenticado usuarioAutenticado = usuarioAtual.exigirEditor();
        Projeto projeto = buscarProjeto(requisicao.getProjetoId(), usuarioAutenticado.empresaId());
        Categoria categoria = buscarCategoria(requisicao.getCategoriaId(), usuarioAutenticado.empresaId());
        var orcamento = requisicao.getOrcamentoId() == null ? null
                : orcamentos.buscarPorIdEEmpresaId(requisicao.getOrcamentoId(), usuarioAutenticado.empresaId())
                        .orElseThrow(() -> new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY,
                                "Orcamento nao encontrado nesta empresa."));
        List<BigDecimal> valoresParcelas = CalculadoraParcelamento.dividirValor(
                requisicao.getValorTotal(), requisicao.getQuantidadeParcelas());
        UUID grupoId = UUID.randomUUID();
        List<Receita> parcelas = new ArrayList<>(valoresParcelas.size());
        for (int indice = 0; indice < valoresParcelas.size(); indice++) {
            Receita parcela = new Receita();
            parcela.setEmpresa(projeto.getEmpresa());
            parcela.setCliente(projeto.getCliente());
            parcela.setProjeto(projeto);
            parcela.setCategoria(categoria);
            parcela.setOrcamento(orcamento);
            parcela.setValor(valoresParcelas.get(indice));
            parcela.setValorTotal(requisicao.getValorTotal().setScale(2));
            parcela.setDataVencimento(CalculadoraParcelamento.adicionarMeses(requisicao.getDataVencimento(), indice));
            parcela.setStatus(requisicao.getStatus());
            parcela.setDescricao(requisicao.getDescricao());
            parcela.setGrupoParcelamentoId(grupoId);
            parcela.setNumeroParcela(indice + 1);
            parcela.setQuantidadeParcelas(valoresParcelas.size());
            parcelas.add(parcela);
        }
        return repositorio.saveAllAndFlush(parcelas).stream().map(ReceitaResponse::deEntidade).toList();
    }

    @Transactional
    public ReceitaResponse atualizar(Long id, AtualizacaoReceitaRequest requisicao) {
        UsuarioAutenticado usuarioAutenticado = usuarioAtual.exigirEditor();
        Projeto projeto = buscarProjeto(requisicao.projetoId(), usuarioAutenticado.empresaId());
        Categoria categoria = buscarCategoria(requisicao.categoriaId(), usuarioAutenticado.empresaId());
        Receita receita = buscarEntidade(id, usuarioAutenticado.empresaId());
        receita.setCliente(projeto.getCliente());
        receita.setProjeto(projeto);
        receita.setCategoria(categoria);
        receita.setValor(requisicao.valor().setScale(2));
        receita.setDataVencimento(requisicao.dataVencimento());
        receita.setStatus(requisicao.status());
        receita.setDescricao(requisicao.descricao());
        return ReceitaResponse.deEntidade(repositorio.saveAndFlush(receita));
    }

    @Transactional
    public ReceitaResponse alterarStatus(Long id, StatusReceita status) {
        Receita receita = buscarEntidade(id, usuarioAtual.exigirEditor().empresaId());
        receita.setStatus(status);
        return ReceitaResponse.deEntidade(repositorio.saveAndFlush(receita));
    }

    @Transactional
    public void excluirGrupo(UUID grupoId) {
        Long empresaId = usuarioAtual.exigirEditor().empresaId();
        if (repositorio.excluirGrupo(grupoId, empresaId) == 0) {
            throw registroNaoEncontrado();
        }
    }

    private Receita buscarEntidade(Long id, Long empresaId) {
        return repositorio.buscarPorIdEEmpresaId(id, empresaId).orElseThrow(this::registroNaoEncontrado);
    }

    private Projeto buscarProjeto(Long id, Long empresaId) {
        return projetos.validarVinculoFinanceiro(id, empresaId);
    }

    private Categoria buscarCategoria(Long id, Long empresaId) {
        return categorias.validarParaLancamento(id, empresaId, TipoCategoria.RECEITA);
    }

    private ExcecaoApi registroNaoEncontrado() {
        return new ExcecaoApi(HttpStatus.NOT_FOUND, "Receita nao encontrada.");
    }
}

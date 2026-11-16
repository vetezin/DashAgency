package com.agencia.financeiro.despesa.service;

import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.categoria.service.CategoriaService;
import com.agencia.financeiro.categoria.enums.TipoCategoria;
import com.agencia.financeiro.categoria.model.Categoria;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import com.agencia.financeiro.compartilhado.service.CalculadoraParcelamento;
import com.agencia.financeiro.despesa.dao.DespesaRepository;
import com.agencia.financeiro.despesa.dto.AtualizacaoDespesaRequest;
import com.agencia.financeiro.despesa.dto.CadastroDespesaRequest;
import com.agencia.financeiro.despesa.dto.DespesaResponse;
import com.agencia.financeiro.despesa.enums.StatusDespesa;
import com.agencia.financeiro.despesa.model.Despesa;
import com.agencia.financeiro.projeto.service.ProjetoService;
import com.agencia.financeiro.projeto.model.Projeto;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DespesaService {
    private final DespesaRepository repositorio;
    private final ProjetoService projetos;
    private final CategoriaService categorias;
    private final UsuarioAutenticadoService usuarioAtual;

    public DespesaService(DespesaRepository repositorio, ProjetoService projetos,
            CategoriaService categorias, UsuarioAutenticadoService usuarioAtual) {
        this.repositorio = repositorio;
        this.projetos = projetos;
        this.categorias = categorias;
        this.usuarioAtual = usuarioAtual;
    }

    public List<DespesaResponse> listar(String busca, String status, Long projetoId, Long categoriaId) {
        UsuarioAutenticado usuarioAutenticado = usuarioAtual.exigirUsuarioAtual();
        StatusDespesa filtroStatus = ("all".equals(status) || "todos".equals(status)) ? null : StatusDespesa.deValorExterno(status);
        return repositorio.pesquisar(usuarioAutenticado.empresaId(), busca == null ? "" : busca.strip(),
                filtroStatus, projetoId, categoriaId).stream().map(DespesaResponse::deEntidade).toList();
    }
    public com.agencia.financeiro.compartilhado.dto.PaginaResponse<DespesaResponse> listar(String busca, String status, Long projetoId, Long categoriaId, int pagina, int tamanho) {
        UsuarioAutenticado usuarioAutenticado = usuarioAtual.exigirUsuarioAtual();
        StatusDespesa filtroStatus = ("all".equals(status) || "todos".equals(status)) ? null : StatusDespesa.deValorExterno(status);
        var paginacao = com.agencia.financeiro.compartilhado.dto.PaginaResponse.solicitar(pagina, tamanho);
        java.util.Map<String, java.math.BigDecimal> totais = new java.util.LinkedHashMap<>();
        totais.put("total", repositorio.somarFiltrado(usuarioAutenticado.empresaId(), busca == null ? "" : busca.strip(),
                filtroStatus, projetoId, categoriaId));
        totais.put("pago", filtroStatus == null || filtroStatus == StatusDespesa.PAGA ? repositorio.somarFiltrado(usuarioAutenticado.empresaId(), busca == null ? "" : busca.strip(),
                StatusDespesa.PAGA, projetoId, categoriaId) : java.math.BigDecimal.ZERO);
        totais.put("pendente", filtroStatus == null || filtroStatus == StatusDespesa.PENDENTE ? repositorio.somarFiltrado(usuarioAutenticado.empresaId(), busca == null ? "" : busca.strip(),
                StatusDespesa.PENDENTE, projetoId, categoriaId) : java.math.BigDecimal.ZERO);
        totais.put("cancelado", filtroStatus == null || filtroStatus == StatusDespesa.CANCELADA ? repositorio.somarFiltrado(usuarioAutenticado.empresaId(), busca == null ? "" : busca.strip(),
                StatusDespesa.CANCELADA, projetoId, categoriaId) : java.math.BigDecimal.ZERO);
        return com.agencia.financeiro.compartilhado.dto.PaginaResponse.dePagina(repositorio.pesquisar(usuarioAutenticado.empresaId(), busca == null ? "" : busca.strip(),
                filtroStatus, projetoId, categoriaId, paginacao).map(DespesaResponse::deEntidade), totais);
    }


    public DespesaResponse buscar(Long id) {
        return DespesaResponse.deEntidade(buscarEntidade(id, usuarioAtual.exigirUsuarioAtual().empresaId()));
    }

    @Transactional
    public List<DespesaResponse> criar(CadastroDespesaRequest requisicao) {
        UsuarioAutenticado usuarioAutenticado = usuarioAtual.exigirEditor();
        Projeto projeto = buscarProjeto(requisicao.getProjetoId(), usuarioAutenticado.empresaId());
        Categoria categoria = buscarCategoria(requisicao.getCategoriaId(), usuarioAutenticado.empresaId());
        List<BigDecimal> valoresParcelas = CalculadoraParcelamento.dividirValor(
                requisicao.getValorTotal(), requisicao.getQuantidadeParcelas());
        UUID grupoId = UUID.randomUUID();
        List<Despesa> parcelas = new ArrayList<>(valoresParcelas.size());
        for (int indice = 0; indice < valoresParcelas.size(); indice++) {
            Despesa parcela = new Despesa();
            parcela.setEmpresa(projeto.getEmpresa());
            parcela.setProjeto(projeto);
            parcela.setCategoria(categoria);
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
        return repositorio.saveAllAndFlush(parcelas).stream().map(DespesaResponse::deEntidade).toList();
    }

    @Transactional
    public DespesaResponse atualizar(Long id, AtualizacaoDespesaRequest requisicao) {
        UsuarioAutenticado usuarioAutenticado = usuarioAtual.exigirEditor();
        Projeto projeto = buscarProjeto(requisicao.projetoId(), usuarioAutenticado.empresaId());
        Categoria categoria = buscarCategoria(requisicao.categoriaId(), usuarioAutenticado.empresaId());
        Despesa despesa = buscarEntidade(id, usuarioAutenticado.empresaId());
        despesa.setProjeto(projeto);
        despesa.setCategoria(categoria);
        despesa.setValor(requisicao.valor().setScale(2));
        despesa.setDataVencimento(requisicao.dataVencimento());
        despesa.setStatus(requisicao.status());
        despesa.setDescricao(requisicao.descricao());
        return DespesaResponse.deEntidade(repositorio.saveAndFlush(despesa));
    }

    @Transactional
    public DespesaResponse alterarStatus(Long id, StatusDespesa status) {
        Despesa despesa = buscarEntidade(id, usuarioAtual.exigirEditor().empresaId());
        despesa.setStatus(status);
        return DespesaResponse.deEntidade(repositorio.saveAndFlush(despesa));
    }

    @Transactional
    public void excluirGrupo(UUID grupoId) {
        Long empresaId = usuarioAtual.exigirEditor().empresaId();
        if (repositorio.excluirGrupo(grupoId, empresaId) == 0) {
            throw registroNaoEncontrado();
        }
    }

    private Despesa buscarEntidade(Long id, Long empresaId) {
        return repositorio.buscarPorIdEEmpresaId(id, empresaId).orElseThrow(this::registroNaoEncontrado);
    }

    private Projeto buscarProjeto(Long id, Long empresaId) {
        return projetos.validarVinculoFinanceiro(id, empresaId);
    }

    private Categoria buscarCategoria(Long id, Long empresaId) {
        return categorias.validarParaLancamento(id, empresaId, TipoCategoria.DESPESA);
    }

    private ExcecaoApi registroNaoEncontrado() {
        return new ExcecaoApi(HttpStatus.NOT_FOUND, "Despesa nao encontrada.");
    }
}

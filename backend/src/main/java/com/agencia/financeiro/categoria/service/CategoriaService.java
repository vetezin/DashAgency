package com.agencia.financeiro.categoria.service;

import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.categoria.dao.CategoriaRepository;
import com.agencia.financeiro.categoria.dto.CategoriaRequest;
import com.agencia.financeiro.categoria.dto.CategoriaResponse;
import com.agencia.financeiro.categoria.enums.TipoCategoria;
import com.agencia.financeiro.categoria.model.Categoria;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import com.agencia.financeiro.empresa.service.EmpresaService;
import com.agencia.financeiro.receita.service.ReceitaConsultaService;
import com.agencia.financeiro.despesa.service.DespesaConsultaService;
import com.agencia.financeiro.compartilhado.model.TotaisLancamentos;
import java.util.List;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CategoriaService {
    private final CategoriaRepository categorias;
    private final EmpresaService empresas;
    private final UsuarioAutenticadoService usuarioAtual;

    private final ReceitaConsultaService receitas;
    private final DespesaConsultaService despesas;

    public CategoriaService(CategoriaRepository categorias, EmpresaService empresas, UsuarioAutenticadoService usuarioAtual,
            ReceitaConsultaService receitas, DespesaConsultaService despesas) {
        this.categorias = categorias;
        this.empresas = empresas;
        this.usuarioAtual = usuarioAtual;
        this.receitas = receitas;
        this.despesas = despesas;
    }

    public List<CategoriaResponse> listar(String busca, String tipo, String status) {
        UsuarioAutenticado usuarioAutenticado = usuarioAtual.exigirUsuarioAtual();
        String padrao = busca == null || busca.isEmpty() ? null : "%" + busca.strip().toLowerCase(Locale.ROOT) + "%";
        TipoCategoria tipoCategoria = ("all".equals(tipo) || "todos".equals(tipo)) ? null : TipoCategoria.deValorExterno(tipo);
        Boolean ativo = ("all".equals(status) || "todos".equals(status)) ? null : ("active".equals(status) || "ativo".equals(status));
        return categorias.pesquisar(usuarioAutenticado.empresaId(), padrao, tipoCategoria, ativo).stream().map(this::montarResposta).toList();
    }
    public com.agencia.financeiro.compartilhado.dto.PaginaResponse<CategoriaResponse> listar(String busca, String tipo, String status, int pagina, int tamanho) {
        UsuarioAutenticado usuarioAutenticado = usuarioAtual.exigirUsuarioAtual();
        String padrao = busca == null || busca.isEmpty() ? null : "%" + busca.strip().toLowerCase(Locale.ROOT) + "%";
        TipoCategoria tipoCategoria = ("all".equals(tipo) || "todos".equals(tipo)) ? null : TipoCategoria.deValorExterno(tipo);
        Boolean ativo = ("all".equals(status) || "todos".equals(status)) ? null : ("active".equals(status) || "ativo".equals(status));
        var paginacao = com.agencia.financeiro.compartilhado.dto.PaginaResponse.solicitar(pagina, tamanho);
        return com.agencia.financeiro.compartilhado.dto.PaginaResponse.dePagina(categorias.pesquisar(usuarioAutenticado.empresaId(), padrao, tipoCategoria, ativo, paginacao).map(this::montarResposta));
    }


    public CategoriaResponse buscar(Long id) {
        return montarResposta(buscarEntidade(id, usuarioAtual.exigirUsuarioAtual().empresaId()));
    }

    @Transactional
    public CategoriaResponse criar(CategoriaRequest requisicao) {
        UsuarioAutenticado usuarioAutenticado = exigirEditor();
        Categoria categoria = new Categoria();
        categoria.setEmpresa(empresas.obterReferencia(usuarioAutenticado.empresaId()));
        aplicarDados(categoria, requisicao);
        return salvar(categoria);
    }

    @Transactional
    public CategoriaResponse atualizar(Long id, CategoriaRequest requisicao) {
        Categoria categoria = buscarParaAtualizacao(id, exigirEditor().empresaId());
        if (categoria.getTipo() != requisicao.getTipo()
                && quantidadeLancamentos(categoria.getEmpresa().getId(), id) > 0) {
            throw new ExcecaoApi(HttpStatus.CONFLICT,
                    "O tipo de uma categoria com lancamentos vinculados nao pode ser alterado.");
        }
        aplicarDados(categoria, requisicao);
        return salvar(categoria);
    }

    @Transactional
    public CategoriaResponse alterarStatus(Long id, boolean ativo) {
        Categoria categoria = buscarParaAtualizacao(id, exigirEditor().empresaId());
        categoria.setAtivo(ativo);
        return salvar(categoria);
    }

    @Transactional
    public void excluir(Long id) {
        Categoria categoria = buscarParaAtualizacao(id, exigirEditor().empresaId());
        try {
            categorias.delete(categoria);
            categorias.flush();
        } catch (DataIntegrityViolationException excecao) {
            throw new ExcecaoApi(HttpStatus.CONFLICT,
                    "Esta categoria possui lancamentos vinculados. Desative-a em vez de excluir.");
        }
    }

    @Transactional
    public Categoria validarParaLancamento(Long id, Long empresaId, TipoCategoria tipo) {
        return categorias.buscarParaAtualizacaoPorIdEEmpresaId(id, empresaId)
                .filter(categoria -> categoria.isAtivo() && categoria.getTipo() == tipo)
                .orElseThrow(() -> new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY,
                        tipo == TipoCategoria.RECEITA
                            ? "Selecione uma categoria de receita ativa desta empresa."
                            : "Selecione uma categoria de despesa ativa desta empresa."));
    }

    private long quantidadeLancamentos(Long empresaId, Long categoriaId) {
        return receitas.calcularTotaisPorCategoria(empresaId, categoriaId).getQuantidadeLancamentos()
                + despesas.calcularTotaisPorCategoria(empresaId, categoriaId).getQuantidadeLancamentos();
    }

    private UsuarioAutenticado exigirEditor() {
        return usuarioAtual.exigirEditor("Voce nao possui permissao para alterar categorias.");
    }

    private Categoria buscarEntidade(Long id, Long empresaId) {
        return categorias.buscarPorIdEEmpresaId(id, empresaId)
                .orElseThrow(() -> new ExcecaoApi(HttpStatus.NOT_FOUND, "Categoria nao encontrada."));
    }

    private CategoriaResponse salvar(Categoria categoria) {
        try {
            return montarResposta(categorias.saveAndFlush(categoria));
        } catch (DataIntegrityViolationException excecao) {
            throw new ExcecaoApi(HttpStatus.CONFLICT, "Ja existe uma categoria com este nome e tipo.");
        }
    }

    private Categoria buscarParaAtualizacao(Long id, Long empresaId) {
        return categorias.buscarParaAtualizacaoPorIdEEmpresaId(id, empresaId)
                .orElseThrow(() -> new ExcecaoApi(HttpStatus.NOT_FOUND, "Categoria nao encontrada."));
    }

    private CategoriaResponse montarResposta(Categoria categoria) {
        Long empresaId = categoria.getEmpresa().getId();
        TotaisLancamentos totaisReceitas = receitas.calcularTotaisPorCategoria(empresaId, categoria.getId());
        TotaisLancamentos totaisDespesas = despesas.calcularTotaisPorCategoria(empresaId, categoria.getId());
        return CategoriaResponse.deEntidade(categoria,
                totaisReceitas.getQuantidadeLancamentos() + totaisDespesas.getQuantidadeLancamentos(),
                totaisReceitas.getValorTotal().add(totaisDespesas.getValorTotal()));
    }

    private void aplicarDados(Categoria categoria, CategoriaRequest requisicao) {
        categoria.setNome(requisicao.getNome());
        categoria.setTipo(requisicao.getTipo());
        categoria.setAtivo(requisicao.getAtivo());
    }
}

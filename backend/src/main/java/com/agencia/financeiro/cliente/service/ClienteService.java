package com.agencia.financeiro.cliente.service;

import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.cliente.dao.ClienteRepository;
import com.agencia.financeiro.cliente.dto.ClienteRequest;
import com.agencia.financeiro.cliente.dto.ClienteResponse;
import com.agencia.financeiro.cliente.model.Cliente;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import com.agencia.financeiro.compartilhado.validacao.ValidacaoCadastro;
import com.agencia.financeiro.empresa.service.EmpresaService;
import java.util.List;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ClienteService {
    private final ClienteRepository clientes;
    private final EmpresaService empresas;
    private final UsuarioAutenticadoService usuarioAtual;

    public ClienteService(ClienteRepository clientes, EmpresaService empresas, UsuarioAutenticadoService usuarioAtual) {
        this.clientes = clientes;
        this.empresas = empresas;
        this.usuarioAtual = usuarioAtual;
    }

    public List<ClienteResponse> listar(String busca, String status) {
        UsuarioAutenticado usuarioAutenticado = usuarioAtual.exigirUsuarioAtual();
        String padrao = busca == null || busca.isEmpty() ? null : "%" + busca.strip().toLowerCase(Locale.ROOT) + "%";
        String digitosBusca = ValidacaoCadastro.extrairDigitos(busca);
        String digitos = digitosBusca == null || digitosBusca.isEmpty() ? null : "%" + digitosBusca + "%";
        Boolean ativo = ("all".equals(status) || "todos".equals(status)) ? null : ("active".equals(status) || "ativo".equals(status));
        return clientes.pesquisar(usuarioAutenticado.empresaId(), padrao, digitos, ativo).stream().map(ClienteResponse::deEntidade).toList();
    }
    public com.agencia.financeiro.compartilhado.dto.PaginaResponse<ClienteResponse> listar(String busca, String status, int pagina, int tamanho) {
        UsuarioAutenticado usuarioAutenticado = usuarioAtual.exigirUsuarioAtual();
        String padrao = busca == null || busca.isEmpty() ? null : "%" + busca.strip().toLowerCase(Locale.ROOT) + "%";
        String digitosBusca = ValidacaoCadastro.extrairDigitos(busca);
        String digitos = digitosBusca == null || digitosBusca.isEmpty() ? null : "%" + digitosBusca + "%";
        Boolean ativo = ("all".equals(status) || "todos".equals(status)) ? null : ("active".equals(status) || "ativo".equals(status));
        var paginacao = com.agencia.financeiro.compartilhado.dto.PaginaResponse.solicitar(pagina, tamanho);
        return com.agencia.financeiro.compartilhado.dto.PaginaResponse.dePagina(clientes.pesquisar(usuarioAutenticado.empresaId(), padrao, digitos, ativo, paginacao).map(ClienteResponse::deEntidade));
    }


    public ClienteResponse buscar(Long id) {
        return ClienteResponse.deEntidade(buscarEntidade(id, usuarioAtual.exigirUsuarioAtual().empresaId()));
    }

    @Transactional
    public ClienteResponse criar(ClienteRequest requisicao) {
        UsuarioAutenticado usuarioAutenticado = exigirEditor();
        Cliente cliente = new Cliente();
        cliente.setEmpresa(empresas.obterReferencia(usuarioAutenticado.empresaId()));
        aplicarDados(cliente, requisicao);
        return salvar(cliente);
    }

    @Transactional
    public ClienteResponse atualizar(Long id, ClienteRequest requisicao) {
        Cliente cliente = buscarEntidade(id, exigirEditor().empresaId());
        aplicarDados(cliente, requisicao);
        return salvar(cliente);
    }

    @Transactional
    public ClienteResponse alterarStatus(Long id, boolean ativo) {
        Cliente cliente = buscarEntidade(id, exigirEditor().empresaId());
        cliente.setAtivo(ativo);
        return salvar(cliente);
    }

    @Transactional
    public void excluir(Long id) {
        Cliente cliente = buscarEntidade(id, exigirEditor().empresaId());
        try {
            clientes.delete(cliente);
            clientes.flush();
        } catch (DataIntegrityViolationException excecao) {
            throw new ExcecaoApi(HttpStatus.CONFLICT,
                    "Este cliente possui projetos ou lancamentos vinculados. Desative-o em vez de excluir.");
        }
    }

    public Cliente validarVinculo(Long id, Long empresaId) {
        return clientes.buscarPorIdEEmpresaId(id, empresaId)
                .orElseThrow(() -> new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY,
                        "Cliente nao encontrado nesta empresa."));
    }

    private UsuarioAutenticado exigirEditor() {
        return usuarioAtual.exigirEditor("Voce nao possui permissao para alterar clientes.");
    }

    private Cliente buscarEntidade(Long id, Long empresaId) {
        return clientes.buscarPorIdEEmpresaId(id, empresaId)
                .orElseThrow(() -> new ExcecaoApi(HttpStatus.NOT_FOUND, "Cliente nao encontrado."));
    }

    private ClienteResponse salvar(Cliente cliente) {
        try {
            return ClienteResponse.deEntidade(clientes.saveAndFlush(cliente));
        } catch (DataIntegrityViolationException excecao) {
            throw new ExcecaoApi(HttpStatus.CONFLICT,
                    "Ja existe um cliente com este e-mail ou CPF/CNPJ nesta empresa.");
        }
    }

    private void aplicarDados(Cliente cliente, ClienteRequest requisicao) {
        cliente.setNome(requisicao.getNome());
        cliente.setNomeEmpresa(requisicao.getNomeEmpresa());
        cliente.setDocumento(requisicao.getDocumento());
        cliente.setEmail(requisicao.getEmail());
        cliente.setTelefone(requisicao.getTelefone());
        cliente.setEndereco(requisicao.getEndereco());
        cliente.setObservacoes(requisicao.getObservacoes());
        cliente.setAtivo(requisicao.getAtivo());
    }
}

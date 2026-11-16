package com.agencia.financeiro.empresa.service;

import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import com.agencia.financeiro.empresa.dao.EmpresaRepository;
import com.agencia.financeiro.empresa.dto.AtualizacaoEmpresaRequest;
import com.agencia.financeiro.empresa.dto.EmpresaResponse;
import com.agencia.financeiro.empresa.enums.StatusEmpresa;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.usuario.service.UsuarioService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class EmpresaService {
    private final EmpresaRepository empresas;
    private final UsuarioService usuarios;
    private final UsuarioAutenticadoService usuarioAtual;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.agencia.financeiro.projeto.dao.ColunaKanbanRepository colunas;

    @org.springframework.beans.factory.annotation.Autowired
    public EmpresaService(EmpresaRepository empresas, UsuarioService usuarios, UsuarioAutenticadoService usuarioAtual) {
        this.empresas = empresas;
        this.usuarios = usuarios;
        this.usuarioAtual = usuarioAtual;
    }

    public EmpresaResponse buscar() {
        return EmpresaResponse.deEntidade(buscarEntidade(usuarioAtual.exigirUsuarioAtual().empresaId()));
    }

    @Transactional
    public EmpresaResponse atualizar(AtualizacaoEmpresaRequest requisicao) {
        Empresa empresa = buscarEntidade(usuarioAtual.exigirEditor(
            "Voce nao possui permissao para alterar os dados da empresa.").empresaId());
        if (empresas.existeOutroComCnpj(requisicao.cnpj(), empresa.getId())) {
            throw new ExcecaoApi(HttpStatus.CONFLICT, "Este CNPJ ja esta cadastrado em outra empresa.");
        }
        empresa.setNome(requisicao.nome());
        empresa.setCnpj(requisicao.cnpj());
        empresa.setEmail(requisicao.email());
        empresa.setTelefone(requisicao.telefone());
        empresa.setEndereco(requisicao.endereco());
        empresa.setSite(requisicao.site());
        empresa.setFusoHorario(requisicao.fusoHorario());
        return EmpresaResponse.deEntidade(empresas.saveAndFlush(empresa));
    }

    @Transactional
    public void desativar() {
        Empresa empresa = buscarEntidade(usuarioAtual.exigirProprietario().empresaId());
        if (empresa.getStatus() == StatusEmpresa.INATIVA) {
            throw new ExcecaoApi(HttpStatus.NOT_FOUND, "Empresa nao encontrada ou ja desativada.");
        }
        empresa.setStatus(StatusEmpresa.INATIVA);
        usuarios.desativarPorEmpresa(empresa.getId());
        empresas.flush();
    }

    public Empresa obterReferencia(Long id) {
        return empresas.getReferenceById(id);
    }

    @Transactional
    public Empresa criarParaCadastro(String nome) {
        Empresa empresa = new Empresa();
        empresa.setNome(nome);
        Empresa salva = empresas.saveAndFlush(empresa);
        if (colunas != null) {
            var c1 = new com.agencia.financeiro.projeto.model.ColunaKanban();
            c1.setEmpresaId(salva.getId()); c1.setNome("Pendente"); c1.setOrdem(1); c1.setEssencial(true);
            var c2 = new com.agencia.financeiro.projeto.model.ColunaKanban();
            c2.setEmpresaId(salva.getId()); c2.setNome("Em Andamento"); c2.setOrdem(2); c2.setEssencial(true);
            var c3 = new com.agencia.financeiro.projeto.model.ColunaKanban();
            c3.setEmpresaId(salva.getId()); c3.setNome("Concluído"); c3.setOrdem(3); c3.setEssencial(true);
            colunas.saveAllAndFlush(java.util.List.of(c1, c2, c3));
        }
        return salva;
    }

    private Empresa buscarEntidade(Long id) {
        return empresas.findById(id).orElseThrow(() ->
            new ExcecaoApi(HttpStatus.NOT_FOUND, "Empresa nao encontrada."));
    }
}

package com.agencia.financeiro.usuario.service;

import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.usuario.dao.UsuarioRepository;
import com.agencia.financeiro.usuario.model.Usuario;
import com.agencia.financeiro.usuario.dto.PreferenciasUsuarioRequest;
import com.agencia.financeiro.usuario.dto.PreferenciasUsuarioResponse;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UsuarioService {
    private final UsuarioRepository usuarios;

    public UsuarioService(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    public Optional<Usuario> buscarPorIdentificador(String identificador) {
        return usuarios.buscarPorIdentificador(identificador);
    }

    public Optional<Usuario> buscarAtivoPorId(Long id) {
        return usuarios.buscarAtivoPorId(id);
    }

    public Optional<Usuario> buscarAtivoPorIdEEmpresa(Long id, Long empresaId) {
        return buscarAtivoPorId(id).filter(usuario -> usuario.getEmpresa().getId().equals(empresaId));
    }

    public PreferenciasUsuarioResponse obterPreferencias(Long id, Long empresaId) {
        return new PreferenciasUsuarioResponse(exigirUsuarioAtivo(id, empresaId).isModoEscuro());
    }

    @Transactional
    public PreferenciasUsuarioResponse atualizarPreferencias(Long id, Long empresaId, PreferenciasUsuarioRequest requisicao) {
        exigirUsuarioAtivo(id, empresaId);
        int atualizados = usuarios.atualizarPreferencias(id, empresaId, requisicao.modoEscuro(),
                OffsetDateTime.now(ZoneOffset.UTC));
        if (atualizados == 0) {
            throw new ExcecaoApi(HttpStatus.UNAUTHORIZED, "Credenciais invalidas.");
        }
        return new PreferenciasUsuarioResponse(requisicao.modoEscuro());
    }

    private Usuario exigirUsuarioAtivo(Long id, Long empresaId) {
        return buscarAtivoPorIdEEmpresa(id, empresaId)
                .orElseThrow(() -> new ExcecaoApi(HttpStatus.UNAUTHORIZED, "Credenciais invalidas."));
    }

    public void validarDisponibilidade(String email, String nomeUsuario) {
        if (buscarPorIdentificador(email).isPresent()) {
            throw new ExcecaoApi(HttpStatus.CONFLICT, "Ja existe um usuario cadastrado com este e-mail.");
        }
        if (buscarPorIdentificador(nomeUsuario).isPresent()) {
            throw new ExcecaoApi(HttpStatus.CONFLICT, "Este nome de usuario ja esta em uso.");
        }
    }

    @Transactional
    public Usuario criarProprietario(Empresa empresa, String nome, String nomeUsuario, String email, String hashSenha) {
        Usuario usuario = new Usuario();
        usuario.setEmpresa(empresa);
        usuario.setNome(nome);
        usuario.setNomeUsuario(nomeUsuario);
        usuario.setEmail(email);
        usuario.setHashSenha(hashSenha);
        return usuarios.save(usuario);
    }

    @Transactional
    public void desativarPorEmpresa(Long empresaId) {
        usuarios.buscarPorEmpresaId(empresaId).forEach(usuario -> usuario.setAtivo(false));
    }
}

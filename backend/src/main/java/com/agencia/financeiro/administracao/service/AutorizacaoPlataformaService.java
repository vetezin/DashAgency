package com.agencia.financeiro.administracao.service;

import com.agencia.financeiro.administracao.dao.ConcessaoPlataformaRepository;
import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AutorizacaoPlataformaService {
    private final UsuarioAutenticadoService sessao;
    private final ConcessaoPlataformaRepository concessoes;

    public AutorizacaoPlataformaService(UsuarioAutenticadoService sessao, ConcessaoPlataformaRepository concessoes) {
        this.sessao = sessao;
        this.concessoes = concessoes;
    }

    public UsuarioAutenticado exigirSuperadmin() {
        UsuarioAutenticado ator = sessao.exigirUsuarioAtual();
        if (!possuiSuperadmin(ator.usuarioId())) {
            throw new ExcecaoApi(HttpStatus.FORBIDDEN, "Permissao de plataforma negada.", "PERMISSAO_PLATAFORMA_NEGADA");
        }
        return ator;
    }

    public boolean possuiSuperadmin(Long usuarioId) {
        return usuarioId != null && usuarioId > 0 && concessoes.buscarAtivaPorUsuarioId(usuarioId).isPresent();
    }
}

package com.agencia.financeiro.autenticacao.seguranca;

import com.agencia.financeiro.usuario.service.UsuarioService;
import com.agencia.financeiro.usuario.model.Usuario;
import java.util.List;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ConversorAutenticacaoUsuario implements Converter<Jwt, AbstractAuthenticationToken> {
    private final UsuarioService usuarios;

    public ConversorAutenticacaoUsuario(UsuarioService usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    @Transactional(readOnly = true)
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Long usuarioId = obterIdentificadorReivindicacao(jwt, "user_id");
        Long empresaId = obterIdentificadorReivindicacao(jwt, "company_id");
        Usuario usuario = usuarios.buscarAtivoPorIdEEmpresa(usuarioId, empresaId)
                .orElseThrow(() -> new OAuth2AuthenticationException("invalid_token"));
        String perfil = usuario.getPerfil().getCodigoAutorizacao();
        UsuarioAutenticado usuarioAutenticado = new UsuarioAutenticado(usuarioId, empresaId, perfil);
        return new UsernamePasswordAuthenticationToken(usuarioAutenticado, null,
                List.of(new SimpleGrantedAuthority("ROLE_" + perfil)));
    }

    private Long obterIdentificadorReivindicacao(Jwt jwt, String nome) {
        Object reivindicacao = jwt.getClaims().get(nome);
        if (!(reivindicacao instanceof Number numero) || numero.longValue() <= 0
                || numero.doubleValue() != numero.longValue()) {
            throw new OAuth2AuthenticationException("invalid_token");
        }
        return numero.longValue();
    }
}

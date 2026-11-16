package com.agencia.financeiro.autenticacao.service;

import com.agencia.financeiro.usuario.model.Usuario;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

@Service
public class TokenJwtService {
    private final JwtEncoder codificador;
    private final long minutosExpiracao;

    public TokenJwtService(JwtEncoder codificador,
            @Value("${app.security.access-token-expire-minutes:60}") long minutosExpiracao) {
        if (minutosExpiracao <= 0) {
            throw new IllegalArgumentException("Expiracao JWT deve ser positiva.");
        }
        this.codificador = codificador;
        this.minutosExpiracao = minutosExpiracao;
    }

    public String emitir(Usuario usuario) {
        Instant agora = Instant.now();
        JwtClaimsSet declaracoes = JwtClaimsSet.builder()
                .subject(usuario.getEmail())
                .issuedAt(agora)
                .expiresAt(agora.plusSeconds(Math.multiplyExact(minutosExpiracao, 60)))
                .claim("user_id", usuario.getId())
                .claim("company_id", usuario.getEmpresa().getId())
                .build();
        return codificador.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), declaracoes))
                .getTokenValue();
    }
}

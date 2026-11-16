package com.agencia.financeiro.autenticacao.configuracao;

import com.agencia.financeiro.autenticacao.seguranca.ConversorAutenticacaoUsuario;
import com.agencia.financeiro.autenticacao.seguranca.AutorizadorAcessoEmpresa;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.*;

@Configuration
@EnableMethodSecurity
public class ConfiguracaoSeguranca {
    @Bean
    SecretKey segredoJwt(@Value("${app.security.jwt-secret-key}") String segredo) {
        byte[] bytes = segredo.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalArgumentException("JWT_SECRET_KEY deve conter ao menos 32 bytes.");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtDecoder decodificadorJwt(SecretKey segredo) {
        NimbusJwtDecoder decodificador = NimbusJwtDecoder.withSecretKey(segredo).macAlgorithm(MacAlgorithm.HS256).build();
        OAuth2TokenValidator<Jwt> exigirExpiracao = jwt -> jwt.getExpiresAt() != null
            ? OAuth2TokenValidatorResult.success()
            : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"));
        decodificador.setJwtValidator(new DelegatingOAuth2TokenValidator<>(new JwtTimestampValidator(Duration.ZERO), exigirExpiracao));
        return decodificador;
    }

    @Bean
    JwtEncoder codificadorJwt(SecretKey segredo) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(segredo));
    }

    @Bean
    PasswordEncoder codificadorSenha() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain cadeiaFiltrosSeguranca(HttpSecurity http, ConversorAutenticacaoUsuario conversorUsuarios,
            ObjectMapper mapeador, AutorizadorAcessoEmpresa politica) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> {})
                .sessionManagement(sessao -> sessao.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(autorizacao -> autorizacao
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/", "/api/saude", "/api/health", "/docs", "/docs/**", "/swagger-ui/**",
                                "/openapi.json", "/openapi.json/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/autenticacao/entrar", "/api/autenticacao/cadastrar-empresa",
                                "/api/auth/login", "/api/auth/register-company").permitAll()
                        .requestMatchers(rotas("/api/autenticacao/usuario-atual", "/api/auth/me",
                                "/api/usuario/preferencias", "/api/empresas/atual", "/api/companies/me")).authenticated()
                        .requestMatchers(rotas("/api/administracao/**")).access(politica::exigirConcessaoPlataforma)
                        .requestMatchers(rotas("/api/clientes/**", "/api/clients/**", "/api/categorias/**", "/api/categories/**",
                                "/api/projetos/**", "/api/projects/**", "/api/receitas/**", "/api/revenues/**",
                                "/api/despesas/**", "/api/expenses/**", "/api/orcamentos/**", "/api/budgets/**",
                                "/api/servicos/**", "/api/agenda/compromissos/**", "/api/painel/resumo", "/api/dashboard/overview"))
                                .access(politica::exigirAssinaturaAtiva)
                        .anyRequest().denyAll())
                .exceptionHandling(erros -> erros
                        .authenticationEntryPoint((requisicao, resposta, falha) -> {
                            resposta.setStatus(401);
                            resposta.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            mapeador.writeValue(resposta.getOutputStream(), Map.of("detalhe", "Token ausente, invalido ou expirado."));
                        })
                        .accessDeniedHandler((requisicao, resposta, falha) -> {
                            resposta.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            if (falha instanceof AuthorizationDeniedException negada
                                    && negada.getAuthorizationResult() instanceof AutorizadorAcessoEmpresa.Negacao decisao) {
                                resposta.setStatus(decisao.status());
                                mapeador.writeValue(resposta.getOutputStream(),
                                        Map.of("detalhe", decisao.detalhe(), "codigo", decisao.codigo()));
                            } else {
                                resposta.setStatus(403);
                                mapeador.writeValue(resposta.getOutputStream(), Map.of("detalhe", "Voce nao possui permissao para esta operacao."));
                            }
                        }))
                .oauth2ResourceServer(recurso -> recurso
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(token -> {
                            try {
                                // A fronteira externa inclui falhas ao abrir/concluir a transacao do conversor.
                                return conversorUsuarios.convert(token);
                            } catch (org.springframework.dao.DataAccessException
                                    | org.springframework.transaction.TransactionException falha) {
                                throw new OAuth2AuthenticationException(new OAuth2Error("SERVICO_INDISPONIVEL"),
                                        "Servico de autenticacao indisponivel.", falha);
                            }
                        }))
                        .authenticationEntryPoint((requisicao, resposta, falha) -> {
                            resposta.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            if (falha instanceof OAuth2AuthenticationException oauth
                                    && "SERVICO_INDISPONIVEL".equals(oauth.getError().getErrorCode())) {
                                resposta.setStatus(503);
                                mapeador.writeValue(resposta.getOutputStream(), Map.of(
                                        "detalhe", "Servico de autenticacao indisponivel.",
                                        "codigo", "SERVICO_INDISPONIVEL"));
                            } else {
                                resposta.setStatus(401);
                                mapeador.writeValue(resposta.getOutputStream(), Map.of("detalhe", "Token invalido ou expirado."));
                            }
                        }))
                .build();
    }

    private static RequestMatcher[] rotas(String... caminhos) {
        var construtor = PathPatternRequestMatcher.withDefaults();
        return Arrays.stream(caminhos).map(construtor::matcher).toArray(RequestMatcher[]::new);
    }

    @Bean
    CorsConfigurationSource configuracaoCors(ObjectMapper mapeador,
            @Value("${app.cors.allowed-origins:http://localhost:3000}") String origens,
            @Value("${app.cors.allowed-origin-regex:}") String expressaoOrigem) throws Exception {
        List<String> origensPermitidas = origens.strip().startsWith("[")
            ? mapeador.readValue(origens, new TypeReference<List<String>>() {})
            : Arrays.stream(origens.split(",")).map(String::strip).filter(valor -> !valor.isEmpty()).toList();
        CorsConfiguration configuracao = new CorsConfiguration() {
            @Override
            public String checkOrigin(String origem) {
                String origemPermitida = super.checkOrigin(origem);
                if (origemPermitida == null && origem != null && !expressaoOrigem.isBlank()
                        && java.util.regex.Pattern.matches(expressaoOrigem, origem)) {
                    return origem;
                }
                return origemPermitida;
            }
        };
        configuracao.setAllowedOrigins(origensPermitidas);
        configuracao.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuracao.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        configuracao.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource fonte = new UrlBasedCorsConfigurationSource();
        fonte.registerCorsConfiguration("/**", configuracao);
        return fonte;
    }
}

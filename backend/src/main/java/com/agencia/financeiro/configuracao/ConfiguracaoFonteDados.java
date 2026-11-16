package com.agencia.financeiro.configuracao;

import com.zaxxer.hikari.HikariDataSource;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration(proxyBeanMethods = false)
public class ConfiguracaoFonteDados {

    @Bean
    @ConfigurationProperties("spring.datasource.hikari")
    HikariDataSource fonteDados(Environment ambiente) {
        String urlInformada = ambiente.getProperty("SPRING_DATASOURCE_URL",
                ambiente.getProperty("spring.datasource.url", ambiente.getProperty("DATABASE_URL")));
        ConfiguracoesConexao configuracoes = configuracoesConexao(urlInformada,
                ambiente.getProperty("SPRING_DATASOURCE_USERNAME",
                        ambiente.getProperty("spring.datasource.username")),
                ambiente.getProperty("SPRING_DATASOURCE_PASSWORD",
                        ambiente.getProperty("spring.datasource.password")));
        HikariDataSource fonteDados = new HikariDataSource();
        fonteDados.setDriverClassName("org.postgresql.Driver");
        fonteDados.setJdbcUrl(configuracoes.urlJdbc());
        fonteDados.setUsername(configuracoes.nomeUsuario());
        fonteDados.setPassword(configuracoes.senha());
        return fonteDados;
    }

    static ConfiguracoesConexao configuracoesConexao(String urlInformada, String nomeUsuario, String senha) {
        if (urlInformada == null || urlInformada.isBlank()) {
            throw new IllegalStateException("Configure SPRING_DATASOURCE_URL ou DATABASE_URL.");
        }
        try {
            String url = urlInformada.startsWith("jdbc:") ? urlInformada.substring(5) : urlInformada;
            URI uri = URI.create(url.replaceFirst("^postgresql\\+psycopg:", "postgresql:"));
            if (!("postgresql".equals(uri.getScheme()) || "postgres".equals(uri.getScheme()))
                    || uri.getHost() == null || uri.getRawPath() == null
                    || uri.getRawPath().length() < 2 || uri.getFragment() != null) {
                throw new IllegalArgumentException();
            }
            if (uri.getRawUserInfo() != null) {
                String[] credenciais = uri.getRawUserInfo().split(":", 2);
                if (nomeUsuario == null) {
                    nomeUsuario = decodificar(credenciais[0]);
                }
                if (senha == null && credenciais.length == 2) {
                    senha = decodificar(credenciais[1]);
                }
            }
            if (nomeUsuario == null || nomeUsuario.isBlank() || senha == null || senha.isBlank()) {
                throw new IllegalStateException("Configure o usuario e a senha do PostgreSQL.");
            }
            String host = uri.getHost();
            if (host.contains(":") && !host.startsWith("[")) {
                host = "[" + host + "]";
            }
            int porta = uri.getPort() == -1 ? 5432 : uri.getPort();
            if (porta < 1 || porta > 65535) {
                throw new IllegalArgumentException();
            }
            String consulta = uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery();
            return new ConfiguracoesConexao("jdbc:postgresql://" + host + ":" + porta
                    + uri.getRawPath() + consulta, nomeUsuario, senha);
        } catch (IllegalArgumentException excecao) {
            // A mensagem original do analisador de URL pode conter credenciais.
            throw new IllegalStateException("URL PostgreSQL invalida. Confira host, porta e nome do banco.");
        }
    }

    private static String decodificar(String valor) {
        return URLDecoder.decode(valor.replace("+", "%2B"), StandardCharsets.UTF_8);
    }

    record ConfiguracoesConexao(String urlJdbc, String nomeUsuario, String senha) {}
}

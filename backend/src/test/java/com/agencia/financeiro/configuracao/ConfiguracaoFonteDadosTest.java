package com.agencia.financeiro.configuracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ConfiguracaoFonteDadosTest {

    @Test
    void converteUrlLegadaEDecodificaCredenciaisPreservandoMais() {
        var configuracoes = ConfiguracaoFonteDados.configuracoesConexao(
                "postgresql+psycopg://test%40user:p%40ss+word@db:5432/dashboard?sslmode=require", null, null);

        assertThat(configuracoes.urlJdbc()).isEqualTo("jdbc:postgresql://db:5432/dashboard?sslmode=require");
        assertThat(configuracoes.nomeUsuario()).isEqualTo("test@user");
        assertThat(configuracoes.senha()).isEqualTo("p@ss+word");
    }

    @Test
    void aceitaUrlJdbcComCredenciaisExplicitasEPortaPadrao() {
        var configuracoes = ConfiguracaoFonteDados.configuracoesConexao(
                "jdbc:postgresql://localhost/dashboard", "test", "test-password");

        assertThat(configuracoes.urlJdbc()).isEqualTo("jdbc:postgresql://localhost:5432/dashboard");
        assertThat(configuracoes.nomeUsuario()).isEqualTo("test");
        assertThat(configuracoes.senha()).isEqualTo("test-password");
    }

    @Test
    void credenciaisExplicitasPrevalecemSobreAsDaUrl() {
        var configuracoes = ConfiguracaoFonteDados.configuracoesConexao(
                "postgres://url-user:url-password@db/dashboard", "environment-user", "environment-password");

        assertThat(configuracoes.nomeUsuario()).isEqualTo("environment-user");
        assertThat(configuracoes.senha()).isEqualTo("environment-password");
    }

    @Test
    void rejeitaConfiguracaoAusenteEOcultaSegredosNosErros() {
        assertThatThrownBy(() -> ConfiguracaoFonteDados.configuracoesConexao(null, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> ConfiguracaoFonteDados.configuracoesConexao(
                "postgresql://private-user:private-password@bad host/dashboard", null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageNotContaining("private-password")
                .hasMessageNotContaining("private-user");
    }

    @Test
    void rejeitaBancosNaoSuportadosECredenciaisAusentes() {
        assertThatThrownBy(() -> ConfiguracaoFonteDados.configuracoesConexao(
                "mysql://user:password@db/dashboard", null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> ConfiguracaoFonteDados.configuracoesConexao(
                "jdbc:postgresql://db/dashboard", null, null))
                .isInstanceOf(IllegalStateException.class);
    }
}

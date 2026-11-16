package com.agencia.financeiro.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

@EnabledIfEnvironmentVariable(named = "TEST_DATABASE_URL", matches = ".+")
class MigracaoLegadaFlywayTest {

    @Test
    void exigeBaselineExplicitoEPreservaDadosLegadosDesdeRevisaoCinco() throws Exception {
        String url = System.getenv("TEST_DATABASE_URL");
        String nomeUsuario = System.getenv("TEST_DATABASE_USERNAME");
        String senha = System.getenv("TEST_DATABASE_PASSWORD");
        String esquema = "migration_test_" + UUID.randomUUID().toString().replace("-", "");

        try (Connection conexao = DriverManager.getConnection(url, nomeUsuario, senha);
                Statement comando = conexao.createStatement()) {
            try {
                Flyway.configure().dataSource(url, nomeUsuario, senha)
                        .schemas(esquema).defaultSchema(esquema).target("5").load().migrate();
                comando.execute("SET search_path TO " + esquema);
                comando.execute("""
                        INSERT INTO companies (name) VALUES ('Synthetic baseline agency');
                        INSERT INTO users (company_id, name, email, password_hash)
                        VALUES (1, 'Synthetic owner', 'baseline@example.test', 'synthetic-password-hash');
                        INSERT INTO clients (company_id, name, email)
                        VALUES (1, 'Synthetic client', 'client@example.test');
                        INSERT INTO projects (company_id, client_id, name, status)
                        VALUES (1, 1, 'Synthetic project', 'active');
                        INSERT INTO categories (company_id, name, type)
                        VALUES (1, 'Synthetic cost', 'expense');
                        INSERT INTO revenues (company_id, client_id, project_id, amount, due_date, status)
                        VALUES (1, 1, 1, 123.45, '2026-11-10', 'pending');
                        INSERT INTO expenses (company_id, project_id, category_id, amount, due_date, status)
                        VALUES (1, 1, 1, 34.56, '2026-11-10', 'pending');
                        DROP TABLE flyway_schema_history;
                        CREATE TABLE alembic_version (version_num VARCHAR(32) PRIMARY KEY);
                        INSERT INTO alembic_version VALUES ('20260728_000005');
                        """);

                Flyway legado = Flyway.configure().dataSource(url, nomeUsuario, senha)
                        .schemas(esquema).defaultSchema(esquema).baselineVersion("5").load();
                assertThatThrownBy(legado::migrate).isInstanceOf(FlywayException.class)
                        .hasMessageContaining("no schema history table");

                legado.baseline();
                assertThat(legado.migrate().migrationsExecuted).isEqualTo(5);
                assertThat(legado.info().current().getVersion().getVersion()).isEqualTo("10");

                try (ResultSet resultado = comando.executeQuery("""
                        SELECT r.id, r.valor, r.valor_total, r.numero_parcela, r.quantidade_parcelas,
                               r.grupo_parcelamento_id, r.categoria_id, e.valor AS valor_despesa,
                               e.valor_total AS total_despesa, e.grupo_parcelamento_id AS grupo_despesa,
                               u.nome_usuario, a.version_num
                        FROM revenues r
                        JOIN expenses e ON e.id = r.id
                        JOIN users u ON u.empresa_id = r.empresa_id
                        CROSS JOIN alembic_version a
                        """)) {
                    assertThat(resultado.next()).isTrue();
                    assertThat(resultado.getLong("id")).isEqualTo(1);
                    assertThat(resultado.getBigDecimal("valor")).isEqualByComparingTo(new BigDecimal("123.45"));
                    assertThat(resultado.getBigDecimal("valor_total")).isEqualByComparingTo("123.45");
                    assertThat(resultado.getInt("numero_parcela")).isEqualTo(1);
                    assertThat(resultado.getInt("quantidade_parcelas")).isEqualTo(1);
                    assertThat(resultado.getObject("grupo_parcelamento_id")).isNotNull();
                    assertThat(resultado.getLong("categoria_id")).isPositive();
                    assertThat(resultado.getBigDecimal("valor_despesa")).isEqualByComparingTo("34.56");
                    assertThat(resultado.getBigDecimal("total_despesa")).isEqualByComparingTo("34.56");
                    assertThat(resultado.getObject("grupo_despesa")).isNotNull();
                    assertThat(resultado.getString("nome_usuario")).isEqualTo("baseline");
                    assertThat(resultado.getString("version_num")).isEqualTo("20260728_000005");
                    assertThat(resultado.next()).isFalse();
                }
                try (ResultSet resultado = comando.executeQuery(
                        "INSERT INTO companies (nome) VALUES ('Synthetic new agency') RETURNING id")) {
                    assertThat(resultado.next()).isTrue();
                    assertThat(resultado.getLong("id")).isEqualTo(2);
                }
            } finally {
                comando.execute("SET search_path TO public");
                comando.execute("DROP SCHEMA IF EXISTS " + esquema + " CASCADE");
            }
        }
    }
}

package com.agencia.financeiro.administracao;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/** Executar somente em PostgreSQL descartavel autorizado; nunca reutilizar URL de producao. */
@EnabledIfSystemProperty(named = "administracao.postgres.autorizado", matches = "true")
class MigracaoAdministracaoTest {
    private String sql(String arquivo, String schema) throws Exception {
        try (var recurso = getClass().getResourceAsStream("/migration/" + arquivo)) {
            assertNotNull(recurso, arquivo);
            return new String(recurso.readAllBytes(), StandardCharsets.UTF_8)
                    .replace("search_path TO public", "search_path TO " + schema)
                    .replace("schemaname = 'public'", "schemaname = '" + schema + "'");
        }
    }

    private void executar(Connection banco, String sql) throws SQLException {
        try (var comando = banco.createStatement()) { comando.execute(sql); }
    }

    private long numero(Connection banco, String sql) throws SQLException {
        try (var comando = banco.createStatement(); var resultado = comando.executeQuery(sql)) {
            assertTrue(resultado.next());
            return resultado.getLong(1);
        }
    }

    @Test
    void sequenciaConstraintsPreservacaoEReaplicacaoAtomica() throws Exception {
        String url = System.getenv("ADMINISTRACAO_TEST_DATABASE_URL");
        assertNotNull(url, "Defina URL JDBC de banco descartavel explicitamente autorizado.");
        assertTrue(url.startsWith("jdbc:postgresql:"));
        String schema = "teste_admin_" + UUID.randomUUID().toString().replace("-", "");
        try (var banco = DriverManager.getConnection(url)) {
            executar(banco, "CREATE SCHEMA " + schema);
            try {
                for (String arquivo : new String[] {"V01_CRIA_ESTRUTURA_INICIAL.sql", "V02_CRIA_ORCAMENTOS.sql",
                        "V03_ADICIONA_PREFERENCIAS_TEMA_USUARIO.sql", "V04_CRIA_SERVICOS.sql"}) {
                    executar(banco, sql(arquivo, schema));
                }
                executar(banco, "SET search_path TO " + schema);
                executar(banco, "INSERT INTO empresas (nome) VALUES ('Fixture administrativa')");
                executar(banco, "INSERT INTO usuarios (empresa_id,nome,nome_usuario,email,hash_senha) "
                        + "VALUES (1,'Fixture','fixture.admin','fixture@example.invalid','nao-utilizavel')");
                executar(banco, "INSERT INTO assinaturas (empresa_id,plano_id,status) VALUES (1,1,'ativa')");
                String migracao = sql("V05_ADMINISTRACAO_PLATAFORMA.sql", schema);
                executar(banco, migracao);
                executar(banco, "SET search_path TO " + schema);
                assertEquals(0, numero(banco, "SELECT count(*) FROM concessoes_plataforma"));
                assertEquals(1, numero(banco, "SELECT count(*) FROM usuarios WHERE perfil='proprietario'"));
                assertEquals(1, numero(banco, "SELECT count(*) FROM assinaturas WHERE versao=0 AND expira_em IS NULL"));
                executar(banco, "UPDATE assinaturas SET status='suspensa' WHERE id=1");
                executar(banco, "INSERT INTO concessoes_plataforma (usuario_id) VALUES (1)");
                assertEquals(0, numero(banco, "SELECT count(*) FROM concessoes_plataforma WHERE ativa"));
                assertThrows(SQLException.class, () -> executar(banco,
                        "INSERT INTO concessoes_plataforma (usuario_id) VALUES (1)"));
                assertThrows(SQLException.class, () -> executar(banco,
                        "INSERT INTO concessoes_plataforma (usuario_id) VALUES (999999)"));
                String evento = "INSERT INTO auditoria_plataforma "
                        + "(ator_usuario_id,empresa_id,assinatura_id,acao,motivo,ocorrido_em,antes,depois) "
                        + "VALUES (1,1,1,'suspender','Fixture',now(),'{}','{}')";
                executar(banco, evento);
                assertThrows(SQLException.class, () -> executar(banco, "DELETE FROM assinaturas WHERE id=1"));
                assertThrows(SQLException.class, () -> executar(banco, "DELETE FROM usuarios WHERE id=1"));
                assertThrows(SQLException.class, () -> executar(banco, "UPDATE auditoria_plataforma SET motivo='Outro'"));
                assertThrows(SQLException.class, () -> executar(banco, "DELETE FROM auditoria_plataforma"));
                assertThrows(SQLException.class, () -> executar(banco, "TRUNCATE auditoria_plataforma"));
                assertThrows(SQLException.class, () -> executar(banco, evento.replace("'{}','{}'", "'{\"senha\":\"x\"}','{}'")));
                assertThrows(SQLException.class, () -> executar(banco, evento.replace("(1,1,1,", "(NULL,1,1,")));
                executar(banco, "INSERT INTO empresas (nome) VALUES ('Outro tenant')");
                assertThrows(SQLException.class, () -> executar(banco, evento.replace("(1,1,1,", "(1,2,1,")));
                assertThrows(SQLException.class, () -> executar(banco, migracao));
                executar(banco, "ROLLBACK");
                executar(banco, "SET search_path TO " + schema);
                assertEquals(1, numero(banco, "SELECT count(*) FROM historico_migrations WHERE versao='V05'"));
                assertEquals(1, numero(banco, "SELECT count(*) FROM auditoria_plataforma"));
            } finally {
                executar(banco, "ROLLBACK");
                executar(banco, "DROP SCHEMA " + schema + " CASCADE");
            }
        }
    }
}

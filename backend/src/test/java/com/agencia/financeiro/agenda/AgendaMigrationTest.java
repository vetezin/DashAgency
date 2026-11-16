package com.agencia.financeiro.agenda;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AgendaMigrationTest {
    @Test void v07PropagaClienteDoProjetoSemAlterarExclusaoOuIsolamento() throws Exception {
        // Contrato do DDL: execucao e efeitos referenciais exigem teste no PostgreSQL autorizado.
        try (var recurso = getClass().getResourceAsStream("/migration/V07_AJUSTA_VINCULO_AGENDA_PROJETO.sql")) {
            assertNotNull(recurso, "Correcao deve ser incremental, sem reescrever V06 aplicada.");
            String sql = new String(recurso.readAllBytes(), StandardCharsets.UTF_8)
                    .replaceAll("(?m)--[^\\r\\n]*", "").replaceAll("\\s+", " ").strip();
            assertTrue(sql.startsWith("BEGIN; SET LOCAL search_path TO public;"));
            assertTrue(sql.contains("ALTER TABLE agenda_compromissos DROP CONSTRAINT fk_agenda_projeto_empresa_cliente;"));
            assertTrue(sql.contains("ADD CONSTRAINT fk_agenda_projeto_empresa_cliente "
                    + "FOREIGN KEY (projeto_id, empresa_id, cliente_id) "
                    + "REFERENCES projetos(id, empresa_id, cliente_id) "
                    + "ON UPDATE CASCADE ON DELETE SET NULL (projeto_id);"));
            assertTrue(sql.contains("INSERT INTO historico_migrations (versao, arquivo) "
                    + "VALUES ('V07', 'V07_AJUSTA_VINCULO_AGENDA_PROJETO.sql');"));
            assertTrue(sql.endsWith("COMMIT;"));
            assertFalse(sql.contains("DROP TABLE"));
        }
    }
}

package com.agencia.financeiro.administracao;

import static org.junit.jupiter.api.Assertions.*;

import com.agencia.financeiro.administracao.dao.ConcessaoPlataformaRepository;
import com.agencia.financeiro.administracao.model.AuditoriaPlataforma;
import com.agencia.financeiro.administracao.model.ConcessaoPlataforma;
import com.agencia.financeiro.usuario.enums.PerfilUsuario;
import jakarta.persistence.Column;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.LockModeType;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.hibernate.annotations.Immutable;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/** Contratos estaticos: nao abre banco nem exige aplicar V05 para rodar a suite comum. */
class EstruturaAdministracaoTest {
    @Test
    void mapeiaConcessaoSeparadaSemPromoverPerfil() throws Exception {
        var usuario = ConcessaoPlataforma.class.getDeclaredField("usuario").getAnnotation(JoinColumn.class);
        assertEquals("usuario_id", usuario.name());
        assertTrue(usuario.unique());
        assertFalse(usuario.nullable());
        assertFalse(usuario.updatable());
        assertEquals(3, PerfilUsuario.values().length);
        var consulta = ConcessaoPlataformaRepository.class.getMethod("buscarAtivaPorUsuarioId", Long.class)
                .getAnnotation(Query.class).value();
        assertTrue(consulta.contains("c.ativa = true"));
        assertTrue(consulta.contains("c.usuario.ativo = true"));
        var lock = ConcessaoPlataformaRepository.class.getMethod("bloquearPorUsuarioId", Long.class)
                .getAnnotation(Lock.class);
        assertEquals(LockModeType.PESSIMISTIC_WRITE, lock.value());
    }

    @Test
    void auditoriaNaoHerdaEntidadeMutavelENaoMapeiaColunasAtualizaveis() {
        assertEquals(Object.class, AuditoriaPlataforma.class.getSuperclass());
        assertTrue(AuditoriaPlataforma.class.isAnnotationPresent(Immutable.class));
        Arrays.stream(AuditoriaPlataforma.class.getDeclaredFields()).forEach(campo -> {
            var coluna = campo.getAnnotation(Column.class);
            if (coluna != null) assertFalse(coluna.updatable(), campo.getName());
        });
    }

    @Test
    void sqlPreparadoTemHistoricoAtomicoAllowlistEProtecaoSemSeed() throws Exception {
        try (var recurso = getClass().getResourceAsStream("/migration/V05_ADMINISTRACAO_PLATAFORMA.sql")) {
            assertNotNull(recurso);
            String sql = new String(recurso.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(sql.contains("BEGIN;"));
            assertTrue(sql.contains("COMMIT;"));
            assertTrue(sql.contains("LOCK TABLE historico_migrations IN EXCLUSIVE MODE"));
            assertTrue(sql.contains("VALUES ('V05', 'V05_ADMINISTRACAO_PLATAFORMA.sql')"));
            assertTrue(sql.contains("ativa BOOLEAN NOT NULL DEFAULT FALSE"));
            assertTrue(sql.contains("ADD COLUMN versao BIGINT NOT NULL DEFAULT 0"));
            assertTrue(sql.contains("'suspensa'"));
            assertTrue(sql.contains("FOREIGN KEY (assinatura_id, empresa_id)"));
            assertTrue(sql.contains("ON DELETE RESTRICT"));
            assertTrue(sql.contains("BEFORE UPDATE OR DELETE OR TRUNCATE"));
            assertTrue(sql.contains("jsonb_typeof(antes) = 'object'"));
            assertFalse(sql.matches("(?is).*INSERT\\s+INTO\\s+concessoes_plataforma.*"));
            assertFalse(sql.matches("(?is).*UPDATE\\s+assinaturas\\s+SET.*"));
            assertFalse(sql.contains("ALTER TABLE usuarios"));
        }
    }
}

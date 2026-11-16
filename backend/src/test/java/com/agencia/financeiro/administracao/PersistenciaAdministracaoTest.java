package com.agencia.financeiro.administracao;

import static org.junit.jupiter.api.Assertions.*;

import com.agencia.financeiro.administracao.dao.AuditoriaPlataformaRepository;
import com.agencia.financeiro.administracao.model.AuditoriaPlataforma;
import com.agencia.financeiro.administracao.model.ConcessaoPlataforma;
import jakarta.persistence.Version;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PersistenciaAdministracaoTest {
    private AuditoriaPlataforma evento(Map<String, Object> antes) {
        return new AuditoriaPlataforma(1L, null, null, null, 2L, "conceder_superadmin",
                "Procedimento controlado", OffsetDateTime.parse("2026-11-12T12:00:00Z"),
                antes, Map.of("ativa", true), 0L, 1L);
    }

    @Test
    void concessaoNasceInativaEVersionadaSeparadaDoPerfil() throws Exception {
        assertFalse(new ConcessaoPlataforma().isAtiva());
        assertTrue(ConcessaoPlataforma.class.getDeclaredField("versao").isAnnotationPresent(Version.class));
    }

    @Test
    void auditoriaCopiaDadosERecusaSegredosObjetosOuCamposDesconhecidos() {
        var dados = new HashMap<String, Object>();
        dados.put("ativa", false);
        var auditoria = evento(dados);
        dados.put("ativa", true);
        assertEquals(false, auditoria.getAntes().get("ativa"));
        assertThrows(UnsupportedOperationException.class, () -> auditoria.getAntes().put("ativa", true));
        assertThrows(IllegalArgumentException.class, () -> evento(Map.of("hash_senha", "segredo")));
        assertThrows(IllegalArgumentException.class, () -> evento(Map.of("status", Map.of("senha", "segredo"))));
        assertThrows(IllegalArgumentException.class, () -> evento(Map.of("status", "texto arbitrario")));
    }

    @Test
    void exigeAtorUnicoMotivoEAlvoCompativel() {
        var agora = OffsetDateTime.parse("2026-11-12T12:00:00Z");
        assertThrows(IllegalArgumentException.class, () -> new AuditoriaPlataforma(null, null,
                null, null, 2L, "conceder_superadmin", "motivo", agora, Map.of(), Map.of(), null, null));
        assertThrows(IllegalArgumentException.class, () -> new AuditoriaPlataforma(1L, "operador",
                null, null, 2L, "conceder_superadmin", "motivo", agora, Map.of(), Map.of(), null, null));
        assertThrows(IllegalArgumentException.class, () -> new AuditoriaPlataforma(1L, null,
                3L, 4L, null, "ativar", " ", agora, Map.of(), Map.of(), null, null));
        assertThrows(IllegalArgumentException.class, () -> new AuditoriaPlataforma(1L, null,
                null, null, 2L, "ativar", "motivo", agora, Map.of(), Map.of(), null, null));
    }

    @Test
    void contratoDeAuditoriaNaoExpoeRemocaoNemAtualizacao() {
        assertTrue(Arrays.stream(AuditoriaPlataformaRepository.class.getMethods())
                .noneMatch(m -> m.getName().startsWith("delete") || m.getName().startsWith("update")));
        assertTrue(Arrays.stream(AuditoriaPlataforma.class.getMethods())
                .noneMatch(m -> m.getName().startsWith("set")));
    }
}

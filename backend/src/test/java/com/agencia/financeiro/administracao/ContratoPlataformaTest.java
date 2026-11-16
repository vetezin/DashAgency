package com.agencia.financeiro.administracao;

import com.agencia.financeiro.assinatura.enums.StatusAssinatura;
import com.agencia.financeiro.assinatura.model.Assinatura;
import com.agencia.financeiro.autenticacao.dto.UsuarioAtualResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.Version;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ContratoPlataformaTest {
    @Test void assinaturaTemVersaoControladaPeloJpa() throws Exception {
        var campo = Assinatura.class.getDeclaredField("versao");
        assertEquals(Long.class, campo.getType());
        assertNotNull(campo.getAnnotation(Version.class));
        assertThrows(NoSuchMethodException.class, () -> Assinatura.class.getMethod("setVersao", Long.class));
    }

    @Test void suspensaSerializaSuspensoEPersisteSuspensa() throws Exception {
        var suspensa = StatusAssinatura.valueOf("SUSPENSA");
        var mapper = new ObjectMapper();
        assertEquals("\"suspenso\"", mapper.writeValueAsString(suspensa));
        assertEquals(suspensa, mapper.readValue("\"suspenso\"", StatusAssinatura.class));
        var conversor = new StatusAssinatura.Conversor();
        assertEquals("suspensa", conversor.convertToDatabaseColumn(suspensa));
        assertEquals(suspensa, conversor.convertToEntityAttribute("suspensa"));
    }

    @Test void construtorLegadoDoContextoNaoConcedePermissao() throws Exception {
        var contexto = new UsuarioAtualResponse(1L, "Nome", "nome", "n@teste.local", true, "proprietario", null, null);
        var json = new ObjectMapper().readTree(new ObjectMapper().writeValueAsString(contexto));
        assertTrue(json.has("permissoes_plataforma"));
        assertTrue(json.get("permissoes_plataforma").isArray());
        assertEquals(0, json.get("permissoes_plataforma").size());
    }
}

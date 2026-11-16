package com.agencia.financeiro.compartilhado.persistencia;

import static org.junit.jupiter.api.Assertions.*;

import com.agencia.financeiro.assinatura.enums.StatusAssinatura;
import com.agencia.financeiro.categoria.enums.TipoCategoria;
import com.agencia.financeiro.despesa.enums.StatusDespesa;
import com.agencia.financeiro.empresa.enums.StatusEmpresa;
import com.agencia.financeiro.projeto.enums.StatusProjeto;
import com.agencia.financeiro.receita.enums.StatusReceita;
import com.agencia.financeiro.usuario.enums.PerfilUsuario;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Convert;
import jakarta.persistence.Converter;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Transient;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;

class ConversaoEnumsTest {
    private record Mapeamento(Class<? extends Enum<?>> tipo, Class<?> conversor,
            List<String> banco, List<String> json) {}

    private static Stream<Mapeamento> mapeamentos() {
        return Stream.of(
                new Mapeamento(StatusAssinatura.class, StatusAssinatura.Conversor.class,
                        List.of("pendente", "ativa", "expirada", "cancelada", "avaliacao", "suspensa"),
                        List.of("pending", "active", "expired", "canceled", "trial", "suspended")),
                new Mapeamento(StatusEmpresa.class, StatusEmpresa.Conversor.class,
                        List.of("ativa", "inativa", "bloqueada"), List.of("active", "inactive", "blocked")),
                new Mapeamento(TipoCategoria.class, TipoCategoria.Conversor.class,
                        List.of("receita", "despesa"), List.of("revenue", "expense")),
                new Mapeamento(PerfilUsuario.class, PerfilUsuario.Conversor.class,
                        List.of("proprietario", "administrador", "membro"), List.of("owner", "admin", "member")),
                new Mapeamento(StatusDespesa.class, StatusDespesa.Conversor.class,
                        List.of("paga", "pendente", "cancelada"), List.of("paid", "pending", "cancelled")),
                new Mapeamento(StatusProjeto.class, StatusProjeto.Conversor.class,
                        List.of("planejado", "ativo", "pausado", "concluido", "cancelado"),
                        List.of("planned", "active", "paused", "completed", "cancelled")),
                new Mapeamento(StatusReceita.class, StatusReceita.Conversor.class,
                        List.of("recebida", "pendente", "cancelada"), List.of("received", "pending", "cancelled")));
    }

    @ParameterizedTest
    @MethodSource("mapeamentos")
    void conversoresExigemAplicacaoExplicita(Mapeamento mapeamento) {
        Converter anotacao = mapeamento.conversor().getAnnotation(Converter.class);
        assertNotNull(anotacao);
        assertFalse(anotacao.autoApply(), mapeamento.tipo().getName());
    }

    @ParameterizedTest
    @MethodSource("mapeamentos")
    void todosAtributosPersistidosUsamConversorSemEnumerated(Mapeamento mapeamento) throws Exception {
        var scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(Entity.class));
        scanner.addIncludeFilter(new AnnotationTypeFilter(MappedSuperclass.class));
        scanner.addIncludeFilter(new AnnotationTypeFilter(Embeddable.class));
        Set<String> atributos = new HashSet<>();
        for (var candidato : scanner.findCandidateComponents("com.agencia.financeiro")) {
            Class<?> entidade = Class.forName(candidato.getBeanClassName());
            assertFalse(entidade.isRecord(), entidade.getName());
            for (var campo : entidade.getDeclaredFields()) {
                assertFalse(campo.isAnnotationPresent(Enumerated.class), campo.toString());
                if (campo.getType() != mapeamento.tipo() || Modifier.isStatic(campo.getModifiers())
                        || Modifier.isTransient(campo.getModifiers()) || campo.isAnnotationPresent(Transient.class)) {
                    continue;
                }
                Convert conversao = campo.getAnnotation(Convert.class);
                assertNotNull(conversao, campo.toString());
                assertEquals(mapeamento.conversor(), conversao.converter(), campo.toString());
                assertFalse(conversao.disableConversion(), campo.toString());
                atributos.add(campo.toString());
            }
            for (var metodo : entidade.getDeclaredMethods()) {
                assertFalse(metodo.isAnnotationPresent(Enumerated.class), metodo.toString());
            }
        }
        assertFalse(atributos.isEmpty(), "Nenhum atributo encontrado para " + mapeamento.tipo());
    }

    @ParameterizedTest
    @MethodSource("mapeamentos")
    @SuppressWarnings("unchecked")
    void preservaRoundtripDosTextosPortuguesesEJsonLegado(Mapeamento mapeamento) throws Exception {
        var conversor = (AttributeConverter<Object, String>) mapeamento.conversor().getConstructor().newInstance();
        var mapper = new ObjectMapper();
        Object[] valores = mapeamento.tipo().getEnumConstants();
        assertEquals(mapeamento.banco().size(), valores.length);
        assertEquals(mapeamento.json().size(), valores.length);
        for (int indice = 0; indice < valores.length; indice++) {
            Object valor = valores[indice];
            String banco = mapeamento.banco().get(indice);
            String json = "\"" + mapeamento.json().get(indice) + "\"";
            assertEquals(banco, conversor.convertToDatabaseColumn(valor));
            assertEquals(valor, conversor.convertToEntityAttribute(banco));
            String externo = (String) mapeamento.tipo().getMethod("getValorExterno").invoke(valor);
            assertEquals("\"" + externo + "\"", mapper.writeValueAsString(valor));
            assertEquals(valor, mapper.readValue("\"" + externo + "\"", mapeamento.tipo()));
            assertEquals(valor, mapper.readValue(json, mapeamento.tipo()));
        }
        assertNull(conversor.convertToDatabaseColumn(null));
        assertNull(conversor.convertToEntityAttribute(null));
        assertThrows(IllegalArgumentException.class, () -> conversor.convertToEntityAttribute("inexistente"));
        assertThrows(Exception.class, () -> mapper.readValue("\"inexistente\"", mapeamento.tipo()));
    }

    @Test
    void contextoAutenticadoPermaneceRecordNaoPersistidoNoPacoteSeguranca() throws Exception {
        Class<?> contexto = Class.forName("com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado");
        assertTrue(contexto.isRecord());
        assertFalse(contexto.isAnnotationPresent(Entity.class));
        assertFalse(contexto.isAnnotationPresent(Embeddable.class));
        assertFalse(contexto.isAnnotationPresent(MappedSuperclass.class));
        assertEquals(List.of("usuarioId", "empresaId", "perfil"),
                Arrays.stream(contexto.getRecordComponents()).map(componente -> componente.getName()).toList());
        assertThrows(ClassNotFoundException.class,
                () -> Class.forName("com.agencia.financeiro.autenticacao.model.UsuarioAutenticado"));
    }
}

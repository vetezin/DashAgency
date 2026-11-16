package com.agencia.financeiro.agenda.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.Arrays;

public enum TipoCompromisso {
    GERAL("geral"), REUNIAO("reuniao"), PRODUCAO("producao"), ENTREGA("entrega"),
    ATENDIMENTO("atendimento"), INTERNO("interno");

    private final String valor;
    TipoCompromisso(String valor) { this.valor = valor; }
    @JsonValue public String getValorExterno() { return valor; }
    @JsonCreator public static TipoCompromisso deValorExterno(String valor) {
        return Arrays.stream(values()).filter(tipo -> tipo.valor.equals(valor)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Tipo de compromisso invalido."));
    }
    @Converter
    public static class Conversor implements AttributeConverter<TipoCompromisso, String> {
        @Override public String convertToDatabaseColumn(TipoCompromisso tipo) {
            return tipo == null ? null : tipo.valor;
        }
        @Override public TipoCompromisso convertToEntityAttribute(String valor) {
            return valor == null ? null : deValorExterno(valor);
        }
    }
}

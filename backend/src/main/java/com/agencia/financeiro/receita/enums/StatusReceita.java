package com.agencia.financeiro.receita.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.Locale;

public enum StatusReceita {
    RECEBIDA("received"),
    PENDENTE("pending"),
    CANCELADA("cancelled");

    private final String valorExterno;

    StatusReceita(String valorExterno) {
        this.valorExterno = valorExterno;
    }

    @JsonValue
    public String getValorExterno() {
        return switch (this) { case RECEBIDA -> "recebido"; case PENDENTE -> "pendente"; case CANCELADA -> "cancelado"; };
    }

    @JsonCreator
    public static StatusReceita deValorExterno(String valor) {
        for (StatusReceita opcao : values()) {
            if (opcao.valorExterno.equals(valor) || opcao.getValorExterno().equals(valor)) {
                return opcao;
            }
        }
        throw new IllegalArgumentException("Valor externo desconhecido.");
    }

    @Converter
    public static class Conversor implements AttributeConverter<StatusReceita, String> {
        @Override
        public String convertToDatabaseColumn(StatusReceita atributo) {
            return atributo == null ? null : atributo.name().toLowerCase(Locale.ROOT);
        }

        @Override
        public StatusReceita convertToEntityAttribute(String valorBanco) {
            return valorBanco == null ? null : StatusReceita.valueOf(valorBanco.toUpperCase(Locale.ROOT));
        }
    }
}

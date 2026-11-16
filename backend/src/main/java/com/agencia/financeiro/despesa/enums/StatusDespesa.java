package com.agencia.financeiro.despesa.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.Locale;

public enum StatusDespesa {
    PAGA("paid"),
    PENDENTE("pending"),
    CANCELADA("cancelled");

    private final String valorExterno;

    StatusDespesa(String valorExterno) {
        this.valorExterno = valorExterno;
    }

    @JsonValue
    public String getValorExterno() {
        return switch (this) { case PAGA -> "pago"; case PENDENTE -> "pendente"; case CANCELADA -> "cancelado"; };
    }

    @JsonCreator
    public static StatusDespesa deValorExterno(String valor) {
        for (StatusDespesa opcao : values()) {
            if (opcao.valorExterno.equals(valor) || opcao.getValorExterno().equals(valor)) {
                return opcao;
            }
        }
        throw new IllegalArgumentException("Valor externo desconhecido.");
    }

    @Converter
    public static class Conversor implements AttributeConverter<StatusDespesa, String> {
        @Override
        public String convertToDatabaseColumn(StatusDespesa atributo) {
            return atributo == null ? null : atributo.name().toLowerCase(Locale.ROOT);
        }

        @Override
        public StatusDespesa convertToEntityAttribute(String valorBanco) {
            return valorBanco == null ? null : StatusDespesa.valueOf(valorBanco.toUpperCase(Locale.ROOT));
        }
    }
}

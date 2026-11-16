package com.agencia.financeiro.categoria.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.Locale;

public enum TipoCategoria {
    RECEITA("revenue"),
    DESPESA("expense");

    private final String valorExterno;

    TipoCategoria(String valorExterno) {
        this.valorExterno = valorExterno;
    }

    @JsonValue
    public String getValorExterno() {
        return switch (this) { case RECEITA -> "receita"; case DESPESA -> "despesa"; };
    }

    @JsonCreator
    public static TipoCategoria deValorExterno(String valor) {
        for (TipoCategoria opcao : values()) {
            if (opcao.valorExterno.equals(valor) || opcao.getValorExterno().equals(valor)) {
                return opcao;
            }
        }
        throw new IllegalArgumentException("Valor externo desconhecido.");
    }

    @Converter
    public static class Conversor implements AttributeConverter<TipoCategoria, String> {
        @Override
        public String convertToDatabaseColumn(TipoCategoria atributo) {
            return atributo == null ? null : atributo.name().toLowerCase(Locale.ROOT);
        }

        @Override
        public TipoCategoria convertToEntityAttribute(String valorBanco) {
            return valorBanco == null ? null : TipoCategoria.valueOf(valorBanco.toUpperCase(Locale.ROOT));
        }
    }
}

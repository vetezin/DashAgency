package com.agencia.financeiro.projeto.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.Locale;

public enum StatusProjeto {
    PLANEJADO("planned"),
    ATIVO("active"),
    PAUSADO("paused"),
    CONCLUIDO("completed"),
    CANCELADO("cancelled");

    private final String valorExterno;

    StatusProjeto(String valorExterno) {
        this.valorExterno = valorExterno;
    }

    @JsonValue
    public String getValorExterno() {
        return switch (this) { case PLANEJADO -> "planejado"; case ATIVO -> "ativo"; case PAUSADO -> "pausado"; case CONCLUIDO -> "concluido"; case CANCELADO -> "cancelado"; };
    }

    @JsonCreator
    public static StatusProjeto deValorExterno(String valor) {
        for (StatusProjeto opcao : values()) {
            if (opcao.valorExterno.equals(valor) || opcao.getValorExterno().equals(valor)) {
                return opcao;
            }
        }
        throw new IllegalArgumentException("Valor externo desconhecido.");
    }

    @Converter
    public static class Conversor implements AttributeConverter<StatusProjeto, String> {
        @Override
        public String convertToDatabaseColumn(StatusProjeto atributo) {
            return atributo == null ? null : atributo.name().toLowerCase(Locale.ROOT);
        }

        @Override
        public StatusProjeto convertToEntityAttribute(String valorBanco) {
            return valorBanco == null ? null : StatusProjeto.valueOf(valorBanco.toUpperCase(Locale.ROOT));
        }
    }
}

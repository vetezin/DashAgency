package com.agencia.financeiro.assinatura.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.Locale;

public enum StatusAssinatura {
    PENDENTE("pending"),
    ATIVA("active"),
    EXPIRADA("expired"),
    CANCELADA("canceled"),
    AVALIACAO("trial"),
    SUSPENSA("suspended");

    private final String valorExterno;

    StatusAssinatura(String valorExterno) {
        this.valorExterno = valorExterno;
    }

    @JsonValue
    public String getValorExterno() {
        return switch (this) { case PENDENTE -> "pendente"; case ATIVA -> "ativo"; case EXPIRADA -> "expirado"; case CANCELADA -> "cancelado"; case AVALIACAO -> "avaliacao"; case SUSPENSA -> "suspenso"; };
    }

    @JsonCreator
    public static StatusAssinatura deValorExterno(String valor) {
        for (StatusAssinatura opcao : values()) {
            if (opcao.valorExterno.equals(valor) || opcao.getValorExterno().equals(valor)) {
                return opcao;
            }
        }
        throw new IllegalArgumentException("Valor externo desconhecido.");
    }

    @Converter
    public static class Conversor implements AttributeConverter<StatusAssinatura, String> {
        @Override
        public String convertToDatabaseColumn(StatusAssinatura atributo) {
            return atributo == null ? null : atributo.name().toLowerCase(Locale.ROOT);
        }

        @Override
        public StatusAssinatura convertToEntityAttribute(String valorBanco) {
            return valorBanco == null ? null : StatusAssinatura.valueOf(valorBanco.toUpperCase(Locale.ROOT));
        }
    }
}

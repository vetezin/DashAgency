package com.agencia.financeiro.empresa.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.Locale;

public enum StatusEmpresa {
    ATIVA("active"),
    INATIVA("inactive"),
    BLOQUEADA("blocked");

    private final String valorExterno;

    StatusEmpresa(String valorExterno) {
        this.valorExterno = valorExterno;
    }

    @JsonValue
    public String getValorExterno() {
        return switch (this) { case ATIVA -> "ativo"; case INATIVA -> "inativo"; case BLOQUEADA -> "bloqueado"; };
    }

    @JsonCreator
    public static StatusEmpresa deValorExterno(String valor) {
        for (StatusEmpresa opcao : values()) {
            if (opcao.valorExterno.equals(valor) || opcao.getValorExterno().equals(valor)) {
                return opcao;
            }
        }
        throw new IllegalArgumentException("Valor externo desconhecido.");
    }

    @Converter
    public static class Conversor implements AttributeConverter<StatusEmpresa, String> {
        @Override
        public String convertToDatabaseColumn(StatusEmpresa atributo) {
            return atributo == null ? null : atributo.name().toLowerCase(Locale.ROOT);
        }

        @Override
        public StatusEmpresa convertToEntityAttribute(String valorBanco) {
            return valorBanco == null ? null : StatusEmpresa.valueOf(valorBanco.toUpperCase(Locale.ROOT));
        }
    }
}

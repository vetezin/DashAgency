package com.agencia.financeiro.usuario.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.Locale;

public enum PerfilUsuario {
    PROPRIETARIO("owner"),
    ADMINISTRADOR("admin"),
    MEMBRO("member");

    private final String valorExterno;

    PerfilUsuario(String valorExterno) {
        this.valorExterno = valorExterno;
    }

    public String getCodigoAutorizacao() {
        return valorExterno;
    }

    @JsonValue
    public String getValorExterno() {
        return switch (this) { case PROPRIETARIO -> "proprietario"; case ADMINISTRADOR -> "administrador"; case MEMBRO -> "membro"; };
    }

    @JsonCreator
    public static PerfilUsuario deValorExterno(String valor) {
        for (PerfilUsuario opcao : values()) {
            if (opcao.valorExterno.equals(valor) || opcao.getValorExterno().equals(valor)) {
                return opcao;
            }
        }
        throw new IllegalArgumentException("Valor externo desconhecido.");
    }

    @Converter
    public static class Conversor implements AttributeConverter<PerfilUsuario, String> {
        @Override
        public String convertToDatabaseColumn(PerfilUsuario atributo) {
            return atributo == null ? null : atributo.name().toLowerCase(Locale.ROOT);
        }

        @Override
        public PerfilUsuario convertToEntityAttribute(String valorBanco) {
            return valorBanco == null ? null : PerfilUsuario.valueOf(valorBanco.toUpperCase(Locale.ROOT));
        }
    }
}

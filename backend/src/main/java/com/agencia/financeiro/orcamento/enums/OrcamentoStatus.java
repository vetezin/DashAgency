package com.agencia.financeiro.orcamento.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.Locale;

public enum OrcamentoStatus {
    PENDENTE("pendente"),
    APROVADO("aprovado"),
    REPROVADO("reprovado");

    private final String valorExterno;

    OrcamentoStatus(String valorExterno) {
        this.valorExterno = valorExterno;
    }

    @JsonValue
    public String getValorExterno() {
        return valorExterno;
    }

    @JsonCreator
    public static OrcamentoStatus deValorExterno(String valor) {
        for (OrcamentoStatus opcao : values()) {
            if (opcao.valorExterno.equals(valor)) {
                return opcao;
            }
        }
        throw new IllegalArgumentException("Valor externo desconhecido: " + valor);
    }

    @Converter
    public static class Conversor implements AttributeConverter<OrcamentoStatus, String> {
        @Override
        public String convertToDatabaseColumn(OrcamentoStatus atributo) {
            return atributo == null ? null : atributo.valorExterno;
        }

        @Override
        public OrcamentoStatus convertToEntityAttribute(String valorBanco) {
            return valorBanco == null ? null : OrcamentoStatus.deValorExterno(valorBanco);
        }
    }
}
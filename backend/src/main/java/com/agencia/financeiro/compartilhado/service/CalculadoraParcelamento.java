package com.agencia.financeiro.compartilhado.service;

import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;

public final class CalculadoraParcelamento {
    private static final BigDecimal CENTAVO = new BigDecimal("0.01");
    private static final BigDecimal VALOR_MAXIMO = new BigDecimal("9999999999.99");

    private CalculadoraParcelamento() {
    }

    public static List<BigDecimal> dividirValor(BigDecimal total, int quantidade) {
        if (total == null || total.signum() <= 0 || total.compareTo(VALOR_MAXIMO) > 0
                || total.stripTrailingZeros().scale() > 2 || quantidade < 1 || quantidade > 60) {
            throw new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, "Valor ou quantidade de parcelas invalido.");
        }
        if (total.compareTo(CENTAVO.multiply(BigDecimal.valueOf(quantidade))) < 0) {
            throw new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Cada parcela deve ter valor de pelo menos R$ 0,01.");
        }
        BigDecimal valorBase = total.divide(BigDecimal.valueOf(quantidade), 2, RoundingMode.DOWN);
        int centavosRestantes = total.subtract(valorBase.multiply(BigDecimal.valueOf(quantidade)))
                .movePointRight(2).intValueExact();
        List<BigDecimal> valoresParcelas = new ArrayList<>(quantidade);
        for (int indice = 0; indice < quantidade; indice++) {
            valoresParcelas.add(indice < centavosRestantes ? valorBase.add(CENTAVO) : valorBase);
        }
        return valoresParcelas;
    }

    public static LocalDate adicionarMeses(LocalDate dataBase, int meses) {
        return dataBase.plusMonths(meses);
    }
}

package com.agencia.financeiro.painel.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface TotalDiario {
    LocalDate getData();
    BigDecimal getTotal();
}

package com.agencia.financeiro.compartilhado.dto;

import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;

public record PaginaResponse<T>(List<T> itens, @JsonProperty("page") int pagina, @JsonProperty("size") int tamanho,
        @JsonProperty("total_itens") long totalItens,
        @JsonProperty("total_paginas") int totalPaginas,
        @JsonInclude(JsonInclude.Include.NON_NULL) Map<String, BigDecimal> totais) {
    public static PageRequest solicitar(int pagina, int tamanho) {
        if (pagina < 1 || tamanho < 1 || tamanho > 100) {
            throw new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Paginacao invalida. Pagina deve ser maior que zero e tamanho deve estar entre 1 e 100.");
        }
        return PageRequest.of(pagina - 1, tamanho);
    }

    public static <T> PaginaResponse<T> dePagina(Page<T> pagina) {
        return dePagina(pagina, null);
    }

    public static <T> PaginaResponse<T> dePagina(Page<T> pagina, Map<String, BigDecimal> totais) {
        return new PaginaResponse<>(pagina.getContent(), pagina.getNumber() + 1, pagina.getSize(),
                pagina.getTotalElements(), pagina.getTotalPages(), totais);
    }
}

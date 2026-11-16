package com.agencia.financeiro.plano.service;

import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import com.agencia.financeiro.plano.dao.PlanoRepository;
import com.agencia.financeiro.plano.model.Plano;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PlanoService {
    private final PlanoRepository planos;

    public PlanoService(PlanoRepository planos) {
        this.planos = planos;
    }

    public Plano buscarInicialAtivo() {
        return planos.buscarPrimeiroAtivo().orElseThrow(() -> new ExcecaoApi(HttpStatus.CONFLICT,
                "Nenhum plano ativo disponivel para cadastro inicial."));
    }
}

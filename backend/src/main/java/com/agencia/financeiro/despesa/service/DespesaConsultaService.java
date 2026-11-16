package com.agencia.financeiro.despesa.service;

import com.agencia.financeiro.compartilhado.model.TotaisLancamentos;
import com.agencia.financeiro.despesa.dao.DespesaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DespesaConsultaService {
    private final DespesaRepository despesas;

    public DespesaConsultaService(DespesaRepository despesas) {
        this.despesas = despesas;
    }

    public TotaisLancamentos calcularTotaisPorCategoria(Long empresaId, Long categoriaId) {
        return despesas.calcularTotaisPorCategoria(empresaId, categoriaId);
    }
}

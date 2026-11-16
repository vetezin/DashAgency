package com.agencia.financeiro.receita.service;

import com.agencia.financeiro.compartilhado.model.TotaisLancamentos;
import com.agencia.financeiro.receita.dao.ReceitaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReceitaConsultaService {
    private final ReceitaRepository receitas;

    public ReceitaConsultaService(ReceitaRepository receitas) {
        this.receitas = receitas;
    }

    public TotaisLancamentos calcularTotaisPorCategoria(Long empresaId, Long categoriaId) {
        return receitas.calcularTotaisPorCategoria(empresaId, categoriaId);
    }
}

package com.agencia.financeiro.painel.dao;

import static org.junit.jupiter.api.Assertions.*;
import com.agencia.financeiro.receita.dao.ReceitaRepository;
import com.agencia.financeiro.despesa.dao.DespesaRepository;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Query;

/** Contract guard only; execution against PostgreSQL remains an integration check. */
class PainelConsultaTest {
    @Test void consultasAgregamParcelasSemCanceladasFuturosOuOutrasEmpresas() throws Exception {
        verificar(ReceitaRepository.class, "Receita", true);
        verificar(DespesaRepository.class, "Despesa", false);
    }
    private void verificar(Class<?> repositorio, String entidade, boolean cliente) throws Exception {
        var metodo = repositorio.getMethod("agruparPorVencimento", Long.class, LocalDate.class, LocalDate.class);
        var query = metodo.getAnnotation(Query.class).value();
        assertTrue(query.contains("sum(r.valor)"));
        assertFalse(query.contains("valorTotal"));
        assertTrue(query.contains("r.empresa.id = :empresaId"));
        assertTrue(query.contains("p.empresa.id = :empresaId"));
        assertTrue(query.contains("cat.empresa.id = :empresaId"));
        if (cliente) assertTrue(query.contains("c.empresa.id = :empresaId"));
        assertTrue(query.contains("Status" + entidade + ".CANCELADA"));
        assertTrue(query.contains("r.status <>"));
        assertTrue(query.contains("r.dataVencimento >= :inicio"));
        assertTrue(query.contains("r.dataVencimento < :fimExclusivo"));
        assertTrue(query.contains("group by r.dataVencimento"));
    }
}

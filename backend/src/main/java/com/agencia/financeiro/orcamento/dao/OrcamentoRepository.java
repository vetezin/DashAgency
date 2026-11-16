package com.agencia.financeiro.orcamento.dao;

import com.agencia.financeiro.orcamento.model.Orcamento;
import com.agencia.financeiro.orcamento.enums.OrcamentoStatus;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrcamentoRepository extends JpaRepository<Orcamento, Long> {

    @Query("select o from Orcamento o where o.id = :id and o.empresa.id = :empresaId")
    Optional<Orcamento> buscarPorIdEEmpresaId(Long id, Long empresaId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Orcamento o where o.id = :id and o.empresa.id = :empresaId")
    Optional<Orcamento> buscarParaAtualizacaoPorIdEEmpresaId(@Param("id") Long id, @Param("empresaId") Long empresaId);

    @Query("""
            select o from Orcamento o
            where o.empresa.id = :empresaId
              and (:status is null or o.status = :status)
              and (:busca is null or lower(o.descricao) like :busca)
              and (cast(:dataInicio as date) is null or o.dataEmissao >= :dataInicio)
              and (cast(:dataFim as date) is null or o.dataEmissao <= :dataFim)
            order by o.dataEmissao desc, o.id desc
            """)
    List<Orcamento> pesquisar(@Param("empresaId") Long empresaId, @Param("busca") String busca,
                           @Param("status") OrcamentoStatus status,
                           @Param("dataInicio") LocalDate dataInicio, @Param("dataFim") LocalDate dataFim);

    @Query(value = """
            select o from Orcamento o
            where o.empresa.id = :empresaId
              and (:status is null or o.status = :status)
              and (:busca is null or lower(o.descricao) like :busca)
              and (cast(:dataInicio as date) is null or o.dataEmissao >= :dataInicio)
              and (cast(:dataFim as date) is null or o.dataEmissao <= :dataFim)
            order by o.dataEmissao desc, o.id desc
            """, countQuery = """
            select count(o) from Orcamento o
            where o.empresa.id = :empresaId
              and (:status is null or o.status = :status)
              and (:busca is null or lower(o.descricao) like :busca)
              and (cast(:dataInicio as date) is null or o.dataEmissao >= :dataInicio)
              and (cast(:dataFim as date) is null or o.dataEmissao <= :dataFim)
            """)
    org.springframework.data.domain.Page<Orcamento> pesquisar(@Param("empresaId") Long empresaId, @Param("busca") String busca,
                           @Param("status") OrcamentoStatus status,
                           @Param("dataInicio") LocalDate dataInicio, @Param("dataFim") LocalDate dataFim, org.springframework.data.domain.Pageable paginacao);

    @Query("""
            select coalesce(sum(o.valorFinal), 0) from Orcamento o
            where o.empresa.id = :empresaId
              and (:status is null or o.status = :status)
              and (:busca is null or lower(o.descricao) like :busca)
              and (cast(:dataInicio as date) is null or o.dataEmissao >= :dataInicio)
              and (cast(:dataFim as date) is null or o.dataEmissao <= :dataFim)
            """)
    java.math.BigDecimal somarFiltrado(@Param("empresaId") Long empresaId, @Param("busca") String busca,
                           @Param("status") OrcamentoStatus status,
                           @Param("dataInicio") LocalDate dataInicio, @Param("dataFim") LocalDate dataFim);
}

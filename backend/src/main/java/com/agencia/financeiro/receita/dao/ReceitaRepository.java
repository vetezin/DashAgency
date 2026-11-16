package com.agencia.financeiro.receita.dao;

import com.agencia.financeiro.compartilhado.model.TotaisLancamentos;
import com.agencia.financeiro.receita.enums.StatusReceita;
import com.agencia.financeiro.receita.model.Receita;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReceitaRepository extends JpaRepository<Receita, Long> {
    boolean existsByOrcamentoIdAndEmpresaId(Long orcamentoId, Long empresaId);

    @Query("""
            select r.dataVencimento as data, sum(r.valor) as total from Receita r
            join r.projeto p
            join r.cliente c
            join r.categoria cat
            where r.empresa.id = :empresaId
              and p.empresa.id = :empresaId
              and c.empresa.id = :empresaId
              and cat.empresa.id = :empresaId
              and r.status <> com.agencia.financeiro.receita.enums.StatusReceita.CANCELADA
              and r.dataVencimento >= :inicio and r.dataVencimento < :fimExclusivo
            group by r.dataVencimento order by r.dataVencimento
            """)
    List<com.agencia.financeiro.painel.model.TotalDiario> agruparPorVencimento(
            @Param("empresaId") Long empresaId,
            @Param("inicio") java.time.LocalDate inicio,
            @Param("fimExclusivo") java.time.LocalDate fimExclusivo);

    @Query("""
            select r from Receita r
            join fetch r.projeto p
            join fetch r.cliente c
            join fetch r.categoria cat
            where r.empresa.id = :empresaId
              and p.empresa.id = :empresaId
              and c.empresa.id = :empresaId
              and cat.empresa.id = :empresaId
              and (:busca = '' or lower(r.descricao) like lower(concat('%', :busca, '%'))
                   or lower(p.nome) like lower(concat('%', :busca, '%'))
                   or lower(cat.nome) like lower(concat('%', :busca, '%')))
              and (:status is null or r.status = :status)
              and (:projetoId is null or p.id = :projetoId)
              and (:categoriaId is null or cat.id = :categoriaId)
            order by r.dataVencimento, r.grupoParcelamentoId, r.numeroParcela
            """)
    List<Receita> pesquisar(
            @Param("empresaId") Long empresaId, @Param("busca") String busca,
            @Param("status") StatusReceita status, @Param("projetoId") Long projetoId,
            @Param("categoriaId") Long categoriaId);

    @Query("""
            select r from Receita r
            join fetch r.projeto p
            join fetch r.cliente c
            join fetch r.categoria cat
            where r.id = :id and r.empresa.id = :empresaId
              and p.empresa.id = :empresaId
              and c.empresa.id = :empresaId
              and cat.empresa.id = :empresaId
            """)
    Optional<Receita> buscarPorIdEEmpresaId(@Param("id") Long id, @Param("empresaId") Long empresaId);

    @Query(value = """
            select r from Receita r
            join fetch r.projeto p
            join fetch r.cliente c
            join fetch r.categoria cat
            where r.empresa.id = :empresaId
              and p.empresa.id = :empresaId
              and c.empresa.id = :empresaId
              and cat.empresa.id = :empresaId
              and (:busca = '' or lower(r.descricao) like lower(concat('%', :busca, '%'))
                   or lower(p.nome) like lower(concat('%', :busca, '%'))
                   or lower(cat.nome) like lower(concat('%', :busca, '%')))
              and (:status is null or r.status = :status)
              and (:projetoId is null or p.id = :projetoId)
              and (:categoriaId is null or cat.id = :categoriaId)
            order by r.dataVencimento, r.grupoParcelamentoId, r.numeroParcela, r.id
            """, countQuery = """
            select count(r) from Receita r
            join r.projeto p
            join r.cliente c
            join r.categoria cat
            where r.empresa.id = :empresaId
              and p.empresa.id = :empresaId
              and c.empresa.id = :empresaId
              and cat.empresa.id = :empresaId
              and (:busca = '' or lower(r.descricao) like lower(concat('%', :busca, '%'))
                   or lower(p.nome) like lower(concat('%', :busca, '%'))
                   or lower(cat.nome) like lower(concat('%', :busca, '%')))
              and (:status is null or r.status = :status)
              and (:projetoId is null or p.id = :projetoId)
              and (:categoriaId is null or cat.id = :categoriaId)
            """)
    org.springframework.data.domain.Page<Receita> pesquisar(
            @Param("empresaId") Long empresaId, @Param("busca") String busca,
            @Param("status") StatusReceita status, @Param("projetoId") Long projetoId,
            @Param("categoriaId") Long categoriaId, org.springframework.data.domain.Pageable paginacao);

    @Query("""
            select coalesce(sum(r.valor), 0) from Receita r
            join r.projeto p
            join r.cliente c
            join r.categoria cat
            where r.empresa.id = :empresaId
              and p.empresa.id = :empresaId
              and c.empresa.id = :empresaId
              and cat.empresa.id = :empresaId
              and (:busca = '' or lower(r.descricao) like lower(concat('%', :busca, '%'))
                   or lower(p.nome) like lower(concat('%', :busca, '%'))
                   or lower(cat.nome) like lower(concat('%', :busca, '%')))
              and (:status is null or r.status = :status)
              and (:projetoId is null or p.id = :projetoId)
              and (:categoriaId is null or cat.id = :categoriaId)
            """)
    java.math.BigDecimal somarFiltrado(
            @Param("empresaId") Long empresaId, @Param("busca") String busca,
            @Param("status") StatusReceita status, @Param("projetoId") Long projetoId,
            @Param("categoriaId") Long categoriaId);

    @Query(value = """
        select count(*) as "quantidadeLancamentos", coalesce(sum(valor), 0) as "valorTotal"
        from receitas where empresa_id = :empresaId and categoria_id = :categoriaId
        """, nativeQuery = true)
    TotaisLancamentos calcularTotaisPorCategoria(@Param("empresaId") Long empresaId, @Param("categoriaId") Long categoriaId);

    @Modifying
    @Query("delete from Receita r where r.grupoParcelamentoId = :grupoId and r.empresa.id = :empresaId")
    int excluirGrupo(@Param("grupoId") UUID grupoId, @Param("empresaId") Long empresaId);
}

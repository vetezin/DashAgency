package com.agencia.financeiro.projeto.dao;

import com.agencia.financeiro.projeto.enums.StatusProjeto;
import com.agencia.financeiro.projeto.model.Projeto;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProjetoRepository extends JpaRepository<Projeto, Long> {
    boolean existsByOrcamentoIdAndEmpresaId(Long orcamentoId, Long empresaId);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Projeto p where p.id = :id and p.empresa.id = :empresaId")
    Optional<Projeto> buscarParaAtualizacaoPorIdEEmpresaId(@Param("id") Long id, @Param("empresaId") Long empresaId);
    @Query("""
            select p from Projeto p join fetch p.cliente c
            where p.id = :id and p.empresa.id = :empresaId and c.empresa.id = :empresaId
            """)
    Optional<Projeto> buscarPorIdEEmpresaId(@Param("id") Long id, @Param("empresaId") Long empresaId);

    @Query("""
            select p from Projeto p join fetch p.cliente c
            where p.empresa.id = :empresaId and c.empresa.id = :empresaId
              and (:status is null or p.status = :status)
              and (:busca is null or lower(p.nome) like :busca
                   or lower(c.nome) like :busca or lower(c.nomeEmpresa) like :busca)
            order by p.nome, p.id
            """)
    List<Projeto> pesquisar(@Param("empresaId") Long empresaId, @Param("busca") String busca,
                         @Param("status") StatusProjeto status);

    @Query(value = """
            select p from Projeto p join fetch p.cliente c
            where p.empresa.id = :empresaId and c.empresa.id = :empresaId
              and (:status is null or p.status = :status)
              and (:busca is null or lower(p.nome) like :busca
                   or lower(c.nome) like :busca or lower(c.nomeEmpresa) like :busca)
            order by p.nome, p.id
            """, countQuery = """
            select count(p) from Projeto p join p.cliente c
            where p.empresa.id = :empresaId and c.empresa.id = :empresaId
              and (:status is null or p.status = :status)
              and (:busca is null or lower(p.nome) like :busca
                   or lower(c.nome) like :busca or lower(c.nomeEmpresa) like :busca)
            """)
    org.springframework.data.domain.Page<Projeto> pesquisar(@Param("empresaId") Long empresaId, @Param("busca") String busca,
                         @Param("status") StatusProjeto status, org.springframework.data.domain.Pageable paginacao);
}

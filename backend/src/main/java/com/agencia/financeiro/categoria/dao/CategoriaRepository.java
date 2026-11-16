package com.agencia.financeiro.categoria.dao;

import com.agencia.financeiro.categoria.enums.TipoCategoria;
import com.agencia.financeiro.categoria.model.Categoria;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {
    @Query("select c from Categoria c where c.id = :id and c.empresa.id = :empresaId")
    Optional<Categoria> buscarPorIdEEmpresaId(Long id, Long empresaId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Categoria c where c.id = :id and c.empresa.id = :empresaId")
    Optional<Categoria> buscarParaAtualizacaoPorIdEEmpresaId(@Param("id") Long id, @Param("empresaId") Long empresaId);

    @Query("""
            select c from Categoria c
            where c.empresa.id = :empresaId
              and (:tipo is null or c.tipo = :tipo)
              and (:ativo is null or c.ativo = :ativo)
              and (:busca is null or lower(c.nome) like :busca)
            order by c.tipo, c.nome, c.id
            """)
    List<Categoria> pesquisar(@Param("empresaId") Long empresaId, @Param("busca") String busca,
                          @Param("tipo") TipoCategoria tipo, @Param("ativo") Boolean ativo);


    @Query(value = """
            select c from Categoria c
            where c.empresa.id = :empresaId
              and (:tipo is null or c.tipo = :tipo)
              and (:ativo is null or c.ativo = :ativo)
              and (:busca is null or lower(c.nome) like :busca)
            order by c.tipo, c.nome, c.id
            """, countQuery = """
            select count(c) from Categoria c
            where c.empresa.id = :empresaId
              and (:tipo is null or c.tipo = :tipo)
              and (:ativo is null or c.ativo = :ativo)
              and (:busca is null or lower(c.nome) like :busca)
            """)
    org.springframework.data.domain.Page<Categoria> pesquisar(@Param("empresaId") Long empresaId, @Param("busca") String busca,
                          @Param("tipo") TipoCategoria tipo, @Param("ativo") Boolean ativo, org.springframework.data.domain.Pageable paginacao);
}

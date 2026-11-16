package com.agencia.financeiro.cliente.dao;

import com.agencia.financeiro.cliente.model.Cliente;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {
    @Query("select c from Cliente c where c.id = :id and c.empresa.id = :empresaId")
    Optional<Cliente> buscarPorIdEEmpresaId(Long id, Long empresaId);

    @Query("""
            select c from Cliente c
            where c.empresa.id = :empresaId
              and (:ativo is null or c.ativo = :ativo)
              and (:busca is null or lower(c.nome) like :busca
                   or lower(c.nomeEmpresa) like :busca or lower(c.email) like :busca
                   or c.documento like :digitos)
            order by c.nome, c.id
            """)
    List<Cliente> pesquisar(@Param("empresaId") Long empresaId, @Param("busca") String busca,
                        @Param("digitos") String digitos, @Param("ativo") Boolean ativo);

    @Query(value = """
            select c from Cliente c
            where c.empresa.id = :empresaId
              and (:ativo is null or c.ativo = :ativo)
              and (:busca is null or lower(c.nome) like :busca
                   or lower(c.nomeEmpresa) like :busca or lower(c.email) like :busca
                   or c.documento like :digitos)
            order by c.nome, c.id
            """, countQuery = """
            select count(c) from Cliente c
            where c.empresa.id = :empresaId
              and (:ativo is null or c.ativo = :ativo)
              and (:busca is null or lower(c.nome) like :busca
                   or lower(c.nomeEmpresa) like :busca or lower(c.email) like :busca
                   or c.documento like :digitos)
            """)
    org.springframework.data.domain.Page<Cliente> pesquisar(@Param("empresaId") Long empresaId, @Param("busca") String busca,
                        @Param("digitos") String digitos, @Param("ativo") Boolean ativo, org.springframework.data.domain.Pageable paginacao);
}

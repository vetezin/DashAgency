package com.agencia.financeiro.servico.dao;

import com.agencia.financeiro.servico.model.Servico;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ServicoRepository extends JpaRepository<Servico, Long> {
    @Query("select s from Servico s where s.id = :id and s.empresa.id = :empresaId")
    Optional<Servico> buscarPorIdEEmpresaId(@Param("id") Long id, @Param("empresaId") Long empresaId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Servico s where s.id = :id and s.empresa.id = :empresaId")
    Optional<Servico> buscarParaAtualizacaoPorIdEEmpresaId(@Param("id") Long id, @Param("empresaId") Long empresaId);

    @Query("""
            select s from Servico s
            where s.empresa.id = :empresaId
              and (:busca is null or lower(s.nome) like :busca)
              and (:ativo is null or s.ativo = :ativo)
            order by s.nome, s.id
            """)
    Page<Servico> pesquisar(@Param("empresaId") Long empresaId, @Param("busca") String busca,
            @Param("ativo") Boolean ativo, Pageable paginacao);
}

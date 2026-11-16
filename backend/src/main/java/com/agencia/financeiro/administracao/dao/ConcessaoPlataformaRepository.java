package com.agencia.financeiro.administracao.dao;

import com.agencia.financeiro.administracao.model.ConcessaoPlataforma;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ConcessaoPlataformaRepository extends JpaRepository<ConcessaoPlataforma, Long> {
    @Query("select c from ConcessaoPlataforma c where c.usuario.id = :usuarioId and c.ativa = true and c.usuario.ativo = true")
    Optional<ConcessaoPlataforma> buscarAtivaPorUsuarioId(@Param("usuarioId") Long usuarioId);

    // Comandos e revogacao devem usar a mesma linha/ordem de locks dentro da transacao.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from ConcessaoPlataforma c where c.usuario.id = :usuarioId")
    Optional<ConcessaoPlataforma> bloquearPorUsuarioId(@Param("usuarioId") Long usuarioId);
}

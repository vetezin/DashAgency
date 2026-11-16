package com.agencia.financeiro.assinatura.dao;

import com.agencia.financeiro.assinatura.model.Assinatura;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssinaturaRepository extends JpaRepository<Assinatura, Long> {
    @Query("select s from Assinatura s where s.empresa.id = :empresaId")
    Optional<Assinatura> buscarPorEmpresaId(Long empresaId);

    // Comando administrativo carrega o alvo com lock pessimista e confere a versao dentro da transacao.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Assinatura s where s.id = :id")
    Optional<Assinatura> bloquearPorId(@Param("id") Long id);
}

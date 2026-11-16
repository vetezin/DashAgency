package com.agencia.financeiro.plano.dao;

import com.agencia.financeiro.plano.model.Plano;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PlanoRepository extends JpaRepository<Plano, Long> {
    @Query("select p from Plano p where p.ativo = true order by p.id limit 1")
    Optional<Plano> buscarPrimeiroAtivo();
}

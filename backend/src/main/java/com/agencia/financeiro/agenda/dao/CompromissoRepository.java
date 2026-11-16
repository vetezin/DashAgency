package com.agencia.financeiro.agenda.dao;

import com.agencia.financeiro.agenda.model.Compromisso;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CompromissoRepository extends JpaRepository<Compromisso, Long> {
    @Query("select c from Compromisso c left join fetch c.cliente left join fetch c.projeto "
            + "where c.empresa.id = :empresaId and c.data between :inicio and :fim "
            + "order by c.data, c.diaInteiro desc, c.horaInicio, c.id")
    List<Compromisso> listar(@Param("empresaId") Long empresaId, @Param("inicio") LocalDate inicio,
            @Param("fim") LocalDate fim);

    @Query("select c from Compromisso c left join fetch c.cliente left join fetch c.projeto "
            + "where c.id = :id and c.empresa.id = :empresaId")
    Optional<Compromisso> buscarPorIdEEmpresaId(@Param("id") Long id, @Param("empresaId") Long empresaId);
}

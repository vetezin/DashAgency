package com.agencia.financeiro.administracao.dao;

import com.agencia.financeiro.administracao.model.AuditoriaPlataforma;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

// Superficie append-only: nao herdar CRUD com delete/saveAll/atualizacao em lote.
public interface AuditoriaPlataformaRepository extends Repository<AuditoriaPlataforma, Long> {
    AuditoriaPlataforma save(AuditoriaPlataforma evento);
    Optional<AuditoriaPlataforma> findById(Long id);
    Page<AuditoriaPlataforma> findAllByOrderByOcorridoEmDescIdDesc(Pageable pageable);
}

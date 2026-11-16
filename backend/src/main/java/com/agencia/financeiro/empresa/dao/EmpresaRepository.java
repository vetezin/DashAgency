package com.agencia.financeiro.empresa.dao;

import com.agencia.financeiro.empresa.model.Empresa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface EmpresaRepository extends JpaRepository<Empresa, Long> {
    @Query("select count(c) > 0 from Empresa c where c.cnpj = :cnpj and c.id <> :id")
    boolean existeOutroComCnpj(String cnpj, Long id);
}

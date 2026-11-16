package com.agencia.financeiro.administracao.dao;

import com.agencia.financeiro.administracao.model.AuditoriaPlataforma;
import com.agencia.financeiro.assinatura.enums.StatusAssinatura;
import com.agencia.financeiro.empresa.enums.StatusEmpresa;
import com.agencia.financeiro.empresa.model.Empresa;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/** Consultas globais escalares: nao carregam contatos nem relacionamentos financeiros. */
public interface AdministracaoConsultaRepository extends Repository<Empresa, Long> {
    interface Linha {
        Long getEmpresaId();
        String getEmpresaNome();
        StatusEmpresa getEmpresaStatus();
        Long getAssinaturaId();
        StatusAssinatura getAssinaturaStatus();
        Long getPlanoId();
        String getPlanoCodigo();
        OffsetDateTime getIniciaEm();
        OffsetDateTime getExpiraEm();
        Long getVersao();
    }

    String CAMPOS = "select e.id as empresaId, e.nome as empresaNome, e.status as empresaStatus, "
            + "s.id as assinaturaId, s.status as assinaturaStatus, p.id as planoId, p.codigo as planoCodigo, "
            + "s.iniciaEm as iniciaEm, s.expiraEm as expiraEm, s.versao as versao ";
    String EMPRESAS = "from Empresa e left join Assinatura s on s.empresa.id = e.id left join s.plano p ";
    String ASSINATURAS = "from Assinatura s join s.empresa e join s.plano p ";
    String FILTRO_EMPRESAS = "where (:busca is null or lower(e.nome) like :busca escape '!') "
            + "and (:statusEmpresa is null or e.status = :statusEmpresa) "
            + "and (:statusAssinatura is null or s.status = :statusAssinatura) ";
    String FILTRO_ASSINATURAS = "where (:empresaId is null or e.id = :empresaId) "
            + "and (:status is null or s.status = :status) ";
    String FILTRO_AUDITORIA = "from AuditoriaPlataforma a where (:empresaId is null or a.empresaId = :empresaId) "
            + "and (:atorId is null or a.atorUsuarioId = :atorId) and (:acao is null or a.acao = :acao) "
            + "and (cast(:inicio as timestamp) is null or a.ocorridoEm >= :inicio) "
            + "and (cast(:fim as timestamp) is null or a.ocorridoEm < :fim) ";

    @Query(value = CAMPOS + EMPRESAS + FILTRO_EMPRESAS + "order by e.id",
            countQuery = "select count(e) " + EMPRESAS + FILTRO_EMPRESAS)
    Page<Linha> empresas(@Param("busca") String busca, @Param("statusEmpresa") StatusEmpresa statusEmpresa,
            @Param("statusAssinatura") StatusAssinatura statusAssinatura, Pageable pagina);

    @Query(CAMPOS + EMPRESAS + "where e.id = :id")
    Optional<Linha> empresa(@Param("id") Long id);

    @Query(value = CAMPOS + ASSINATURAS + FILTRO_ASSINATURAS + "order by s.id",
            countQuery = "select count(s) " + ASSINATURAS + FILTRO_ASSINATURAS)
    Page<Linha> assinaturas(@Param("empresaId") Long empresaId, @Param("status") StatusAssinatura status,
            Pageable pagina);

    @Query(CAMPOS + ASSINATURAS + "where s.id = :id")
    Optional<Linha> assinatura(@Param("id") Long id);

    @Query(value = "select a " + FILTRO_AUDITORIA + "order by a.ocorridoEm desc, a.id desc",
            countQuery = "select count(a) " + FILTRO_AUDITORIA)
    Page<AuditoriaPlataforma> auditoria(@Param("empresaId") Long empresaId, @Param("atorId") Long atorId,
            @Param("acao") String acao, @Param("inicio") OffsetDateTime inicio, @Param("fim") OffsetDateTime fim,
            Pageable pagina);
}

package com.agencia.financeiro.administracao.model;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import lombok.Getter;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "auditoria_plataforma")
@Immutable
@Getter
public class AuditoriaPlataforma {
    private static final Set<String> ACOES_CONCESSAO = Set.of("conceder_superadmin", "revogar_superadmin");
    private static final Set<String> ACOES_ASSINATURA = Set.of("ativar", "suspender", "reativar", "alterar_validade");
    private static final Set<String> STATUS = Set.of("pendente", "ativa", "expirada", "cancelada", "avaliacao", "suspensa");
    private static final Set<String> IDS = Set.of("empresa_id", "assinatura_id", "usuario_id", "versao");
    private static final Set<String> DATAS = Set.of("inicia_em", "expira_em");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // IDs escalares evitam carregar ou serializar identidades/entidades financeiras; FKs no SQL.
    @Column(name = "ator_usuario_id", updatable = false)
    private Long atorUsuarioId;
    @Column(name = "ator_operacional", length = 120, updatable = false)
    private String atorOperacional;
    @Column(name = "empresa_id", updatable = false)
    private Long empresaId;
    @Column(name = "assinatura_id", updatable = false)
    private Long assinaturaId;
    @Column(name = "usuario_alvo_id", updatable = false)
    private Long usuarioAlvoId;
    @Column(name = "acao", nullable = false, length = 30, updatable = false)
    private String acao;
    @Column(name = "motivo", nullable = false, length = 500, updatable = false)
    private String motivo;
    @Column(name = "ocorrido_em", nullable = false, updatable = false)
    private OffsetDateTime ocorridoEm;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "antes", nullable = false, columnDefinition = "jsonb", updatable = false)
    private Map<String, Object> antes;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "depois", nullable = false, columnDefinition = "jsonb", updatable = false)
    private Map<String, Object> depois;
    @Column(name = "versao_anterior", updatable = false)
    private Long versaoAnterior;
    @Column(name = "versao_posterior", updatable = false)
    private Long versaoPosterior;

    protected AuditoriaPlataforma() {}

    public AuditoriaPlataforma(Long atorUsuarioId, String atorOperacional, Long empresaId,
            Long assinaturaId, Long usuarioAlvoId, String acao, String motivo, OffsetDateTime ocorridoEm,
            Map<String, Object> antes, Map<String, Object> depois, Long versaoAnterior, Long versaoPosterior) {
        if ((atorUsuarioId == null) == (atorOperacional == null)) {
            throw new IllegalArgumentException("Exatamente um ator deve ser informado.");
        }
        if (atorOperacional != null && !atorOperacional.matches("[A-Za-z0-9._:@/-]{1,120}")) {
            throw new IllegalArgumentException("Identificador operacional invalido.");
        }
        if (acao == null) throw new IllegalArgumentException("Acao obrigatoria.");
        boolean concessao = ACOES_CONCESSAO.contains(acao);
        if (!(concessao && usuarioAlvoId != null && empresaId == null && assinaturaId == null)
                && !(ACOES_ASSINATURA.contains(acao) && usuarioAlvoId == null && empresaId != null && assinaturaId != null)) {
            throw new IllegalArgumentException("Acao e alvo incompativeis.");
        }
        if (motivo == null || motivo.isBlank() || motivo.length() > 500 || ocorridoEm == null) {
            throw new IllegalArgumentException("Motivo e instante obrigatorios.");
        }
        if ((versaoAnterior == null) != (versaoPosterior == null)
                || (versaoAnterior != null && (versaoAnterior < 0 || versaoPosterior != versaoAnterior + 1))) {
            throw new IllegalArgumentException("Versoes incompativeis.");
        }
        this.atorUsuarioId = atorUsuarioId;
        this.atorOperacional = atorOperacional;
        this.empresaId = empresaId;
        this.assinaturaId = assinaturaId;
        this.usuarioAlvoId = usuarioAlvoId;
        this.acao = acao;
        this.motivo = motivo.strip();
        this.ocorridoEm = ocorridoEm.withOffsetSameInstant(ZoneOffset.UTC);
        this.antes = copiarDados(antes, concessao);
        this.depois = copiarDados(depois, concessao);
        this.versaoAnterior = versaoAnterior;
        this.versaoPosterior = versaoPosterior;
    }

    public Map<String, Object> getAntes() { return Collections.unmodifiableMap(antes); }
    public Map<String, Object> getDepois() { return Collections.unmodifiableMap(depois); }

    private static Map<String, Object> copiarDados(Map<String, Object> dados, boolean concessao) {
        if (dados == null) throw new IllegalArgumentException("Dados de auditoria obrigatorios.");
        var copia = new LinkedHashMap<String, Object>();
        dados.forEach((campo, valor) -> {
            boolean valido = IDS.contains(campo) && (valor instanceof Long || valor instanceof Integer)
                    && ((Number) valor).longValue() >= (campo.equals("versao") ? 0 : 1);
            valido |= concessao && campo.equals("ativa") && valor instanceof Boolean;
            valido |= !concessao && campo.equals("status") && valor instanceof String && STATUS.contains(valor);
            if (!concessao && DATAS.contains(campo)) {
                if (valor == null) valido = true;
                else if (valor instanceof String texto) {
                    try { OffsetDateTime.parse(texto); valido = true; }
                    catch (java.time.format.DateTimeParseException e) { valido = false; }
                }
            }
            if (!valido) throw new IllegalArgumentException("Campo ou valor de auditoria nao permitido: " + campo);
            copia.put(campo, valor);
        });
        return copia;
    }
}

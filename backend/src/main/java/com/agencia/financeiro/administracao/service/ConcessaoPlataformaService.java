package com.agencia.financeiro.administracao.service;

import com.agencia.financeiro.administracao.dao.AuditoriaPlataformaRepository;
import com.agencia.financeiro.administracao.dao.ConcessaoPlataformaRepository;
import com.agencia.financeiro.administracao.model.AuditoriaPlataforma;
import com.agencia.financeiro.administracao.model.ConcessaoPlataforma;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import com.agencia.financeiro.usuario.model.Usuario;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;

/** Primitiva operacional: nao constitui canal autenticado de provisionamento. Nunca expor via REST. */
@Service
@Transactional
public class ConcessaoPlataformaService {
    private final EntityManager em;
    private final ConcessaoPlataformaRepository concessoes;
    private final AuditoriaPlataformaRepository auditoria;

    public ConcessaoPlataformaService(EntityManager em, ConcessaoPlataformaRepository concessoes,
            AuditoriaPlataformaRepository auditoria) {
        this.em = em;
        this.concessoes = concessoes;
        this.auditoria = auditoria;
    }

    public void conceder(Long usuarioAlvoId, String atorOperacional, String motivo) {
        alterar(usuarioAlvoId, atorOperacional, motivo, true);
    }

    public void revogar(Long usuarioAlvoId, String atorOperacional, String motivo) {
        alterar(usuarioAlvoId, atorOperacional, motivo, false);
    }

    private void alterar(Long usuarioId, String atorOperacional, String motivo, boolean ativa) {
        if (RequestContextHolder.getRequestAttributes() != null) {
            throw new ExcecaoApi(HttpStatus.FORBIDDEN, "Concessao operacional indisponivel via web.");
        }
        if (usuarioId == null || usuarioId <= 0 || atorOperacional == null
                || !atorOperacional.matches("[A-Za-z0-9._:@/-]{1,120}")
                || motivo == null || motivo.isBlank() || motivo.length() > 500) {
            throw new ExcecaoApi(HttpStatus.UNPROCESSABLE_ENTITY, "Alvo, ator operacional e motivo validos obrigatorios.");
        }
        // Ordem unica: usuario, concessao. A linha do usuario serializa tambem a primeira concessao.
        Usuario usuario = em.find(Usuario.class, usuarioId, LockModeType.PESSIMISTIC_WRITE);
        if (usuario == null) throw new ExcecaoApi(HttpStatus.NOT_FOUND, "Usuario nao encontrado.");
        if (ativa && !usuario.isAtivo()) {
            throw new ExcecaoApi(HttpStatus.CONFLICT, "Usuario inativo nao pode receber concessao.");
        }
        ConcessaoPlataforma concessao = concessoes.bloquearPorUsuarioId(usuarioId).orElse(null);
        boolean antes = concessao != null && concessao.isAtiva();
        if (antes == ativa) {
            throw new ExcecaoApi(HttpStatus.CONFLICT, "Concessao ja se encontra no estado solicitado.");
        }
        if (concessao == null) {
            concessao = new ConcessaoPlataforma();
            concessao.setUsuario(usuario);
        }
        concessao.setAtiva(ativa);
        concessoes.saveAndFlush(concessao);
        auditoria.save(new AuditoriaPlataforma(null, atorOperacional, null, null, usuarioId,
                ativa ? "conceder_superadmin" : "revogar_superadmin", motivo,
                OffsetDateTime.now(ZoneOffset.UTC), Map.of("usuario_id", usuarioId, "ativa", antes),
                Map.of("usuario_id", usuarioId, "ativa", ativa), null, null));
        // Forca falhas de auditoria antes do retorno; nao captura excecao que deve abortar a transacao.
        em.flush();
    }
}

package com.agencia.financeiro.assinatura.service;

import com.agencia.financeiro.assinatura.dao.AssinaturaRepository;
import com.agencia.financeiro.assinatura.enums.StatusAssinatura;
import com.agencia.financeiro.assinatura.model.Assinatura;
import com.agencia.financeiro.empresa.enums.StatusEmpresa;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.plano.model.Plano;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AssinaturaService {
    private final AssinaturaRepository assinaturas;
    private final Clock relogio;

    @org.springframework.beans.factory.annotation.Autowired
    public AssinaturaService(AssinaturaRepository assinaturas) {
        this(assinaturas, Clock.systemUTC());
    }

    public AssinaturaService(AssinaturaRepository assinaturas, Clock relogio) {
        this.assinaturas = assinaturas;
        this.relogio = relogio;
    }

    @Transactional
    public Assinatura criarInicial(Empresa empresa, Plano plano) {
        Assinatura assinatura = new Assinatura();
        assinatura.setEmpresa(empresa);
        assinatura.setPlano(plano);
        return assinaturas.saveAndFlush(assinatura);
    }

    public ContextoAssinatura obterContexto(Empresa empresa) {
        return assinaturas.buscarPorEmpresaId(empresa.getId()).map(assinatura -> {
            Plano plano = assinatura.getPlano();
            boolean acessoPermitido = empresa.getStatus() == StatusEmpresa.ATIVA
                    && acessoPermitido(assinatura, agora());
            return new ContextoAssinatura(assinatura.getId(), assinatura.getStatus().getValorExterno(),
                    plano.getId(), plano.getCodigo(), plano.getNome(), assinatura.getExpiraEm(), acessoPermitido);
        }).orElse(null);
    }

    public OffsetDateTime agora() {
        return OffsetDateTime.now(relogio).withOffsetSameInstant(ZoneOffset.UTC);
    }

    /**
     * Regra temporal unica: contexto do negocio e administracao consultam o mesmo acesso efetivo.
     * Limite de expiracao exclusivo (agora &gt;= expira bloqueia) e inicio futuro bloqueiam acesso.
     */
    public boolean acessoPermitido(Assinatura assinatura, OffsetDateTime agora) {
        return assinatura != null && acessoPermitido(assinatura.getStatus(), assinatura.getIniciaEm(),
                assinatura.getExpiraEm(), agora);
    }

    public boolean acessoPermitido(StatusAssinatura status, OffsetDateTime inicio, OffsetDateTime expiracao,
            OffsetDateTime agora) {
        return status == StatusAssinatura.ATIVA && (inicio == null || !inicio.isAfter(agora))
                && (expiracao == null || agora.isBefore(expiracao));
    }

    public record ContextoAssinatura(Long id, String status, Long planoId, String codigoPlano,
            String nomePlano, OffsetDateTime expiraEm, boolean acessoPermitido) {
    }
}

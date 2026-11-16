package com.agencia.financeiro.administracao;

import com.agencia.financeiro.administracao.dao.*;
import com.agencia.financeiro.administracao.dto.*;
import com.agencia.financeiro.administracao.model.*;
import com.agencia.financeiro.administracao.service.*;
import com.agencia.financeiro.assinatura.dao.AssinaturaRepository;
import com.agencia.financeiro.assinatura.enums.StatusAssinatura;
import com.agencia.financeiro.assinatura.model.Assinatura;
import com.agencia.financeiro.assinatura.service.AssinaturaService;
import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.plano.model.Plano;
import com.agencia.financeiro.usuario.model.Usuario;
import jakarta.persistence.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.test.util.ReflectionTestUtils;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdministracaoAssinaturaTest {
    final OffsetDateTime agora = OffsetDateTime.parse("2026-11-12T12:00:00Z");
    final AssinaturaRepository assinaturas = mock(AssinaturaRepository.class);
    final AutorizacaoPlataformaService autorizacao = mock(AutorizacaoPlataformaService.class);
    final ConcessaoPlataformaRepository concessoes = mock(ConcessaoPlataformaRepository.class);
    final AuditoriaPlataformaRepository auditoria = mock(AuditoriaPlataformaRepository.class);
    final EntityManager em = mock(EntityManager.class);
    final AssinaturaService regra = new AssinaturaService(assinaturas, Clock.fixed(agora.toInstant(), ZoneOffset.UTC));
    final AdministracaoAssinaturaService servico = new AdministracaoAssinaturaService(autorizacao, concessoes, assinaturas, auditoria, em, regra);
    Assinatura assinatura;

    @BeforeEach void preparar() {
        // Principal mock evita acoplar a autorizacao viva, coberta em T2.
        UsuarioAutenticado ator = mock(UsuarioAutenticado.class);
        when(ator.usuarioId()).thenReturn(10L);
        when(autorizacao.exigirSuperadmin()).thenReturn(ator);
        Usuario usuario = new Usuario(); usuario.setId(10L);
        when(em.find(Usuario.class, 10L, LockModeType.PESSIMISTIC_WRITE)).thenReturn(usuario);
        ConcessaoPlataforma concessao = new ConcessaoPlataforma(); concessao.setUsuario(usuario); concessao.setAtiva(true);
        when(concessoes.bloquearPorUsuarioId(10L)).thenReturn(Optional.of(concessao));
        assinatura = new Assinatura(); assinatura.setId(20L);
        Empresa empresa = new Empresa(); empresa.setId(30L); empresa.setNome("Alvo"); assinatura.setEmpresa(empresa);
        Plano plano = new Plano(); plano.setId(40L); assinatura.setPlano(plano);
        ReflectionTestUtils.setField(assinatura, "versao", 0L);
        when(assinaturas.bloquearPorId(20L)).thenReturn(Optional.of(assinatura));
        when(assinaturas.saveAndFlush(assinatura)).thenAnswer(i -> { ReflectionTestUtils.setField(assinatura, "versao", assinatura.getVersao()+1); return assinatura; });
        when(auditoria.save(any())).thenAnswer(i -> { AuditoriaPlataforma a = i.getArgument(0); ReflectionTestUtils.setField(a, "id", 90L); return a; });
    }
    ValidadeAssinaturaRequest validade() { return new ValidadeAssinaturaRequest("Contrato aprovado", 0L, agora.plusDays(30)); }
    void status(int esperado, Runnable acao) { assertEquals(esperado, assertThrows(ExcecaoApi.class, acao::run).getStatus().value()); }

    @Test void ativaAuditaAllowlistSemMudarEmpresaPlano() {
        var empresa = assinatura.getEmpresa(); var plano = assinatura.getPlano();
        var resposta = servico.ativar(20L, validade());
        assertEquals(StatusAssinatura.ATIVA, assinatura.getStatus()); assertEquals(agora, assinatura.getIniciaEm());
        assertEquals(1L, resposta.versao()); assertEquals(90L, resposta.auditoriaId()); assertTrue(resposta.acessoPermitido());
        assertSame(empresa, assinatura.getEmpresa()); assertSame(plano, assinatura.getPlano());
        var captor = org.mockito.ArgumentCaptor.forClass(AuditoriaPlataforma.class); verify(auditoria).save(captor.capture());
        var evento = captor.getValue(); assertEquals(10L, evento.getAtorUsuarioId()); assertEquals("ativar", evento.getAcao());
        assertEquals(Set.of("empresa_id","assinatura_id","status","inicia_em","expira_em","versao"), evento.getDepois().keySet());
        assertEquals("pendente", evento.getAntes().get("status")); assertEquals("ativa", evento.getDepois().get("status"));
        var ordem = inOrder(autorizacao, em, concessoes, assinaturas, auditoria);
        ordem.verify(autorizacao).exigirSuperadmin(); ordem.verify(em).find(Usuario.class, 10L, LockModeType.PESSIMISTIC_WRITE);
        ordem.verify(em).refresh(any(Usuario.class)); ordem.verify(concessoes).bloquearPorUsuarioId(10L);
        ordem.verify(em).refresh(any(ConcessaoPlataforma.class)); ordem.verify(assinaturas).bloquearPorId(20L);
        ordem.verify(em).refresh(assinatura); ordem.verify(assinaturas).saveAndFlush(assinatura); ordem.verify(auditoria).save(any()); ordem.verify(em).flush();
    }
    @Test void suspendePreservandoNullLegadoEDatas() {
        assinatura.setStatus(StatusAssinatura.ATIVA);
        var resposta = servico.suspender(20L, new AcaoAssinaturaRequest("Pausa",0L));
        assertEquals(StatusAssinatura.SUSPENSA, assinatura.getStatus()); assertNull(assinatura.getExpiraEm()); assertFalse(resposta.acessoPermitido());
    }
    @ParameterizedTest @EnumSource(value=StatusAssinatura.class, names={"SUSPENSA","EXPIRADA"})
    void reativaSomenteElegiveis(StatusAssinatura estado) { assinatura.setStatus(estado); servico.reativar(20L, validade()); assertEquals(StatusAssinatura.ATIVA, assinatura.getStatus()); }
    @ParameterizedTest @EnumSource(value=StatusAssinatura.class, names={"CANCELADA","AVALIACAO","ATIVA","PENDENTE"})
    void reativacaoIncompativel409(StatusAssinatura estado) { assinatura.setStatus(estado); status(409, () -> servico.reativar(20L,validade())); verifyNoInteractions(auditoria); }
    @ParameterizedTest @EnumSource(value=StatusAssinatura.class, names={"PENDENTE","ATIVA","SUSPENSA","EXPIRADA"})
    void validadeNaoAlteraStatus(StatusAssinatura estado) { assinatura.setStatus(estado); servico.alterarValidade(20L, validade()); assertEquals(estado,assinatura.getStatus()); }
    @ParameterizedTest @EnumSource(value=StatusAssinatura.class, names={"CANCELADA","AVALIACAO"})
    void validadeNaoRessuscita(StatusAssinatura estado) { assinatura.setStatus(estado); status(409, () -> servico.alterarValidade(20L,validade())); }
    @Test void versaoAntigaERepeticaoNaoDuplicamEvento() {
        servico.ativar(20L, validade()); status(409, () -> servico.ativar(20L, validade()));
        status(409, () -> servico.ativar(20L,new ValidadeAssinaturaRequest("Repetido",1L,agora.plusDays(30)))); verify(auditoria,times(1)).save(any());
    }
    @Test void validadeIgualNaoAudita() { assinatura.setExpiraEm(validade().expiraEm()); status(409, () -> servico.alterarValidade(20L,validade())); verifyNoInteractions(auditoria); }
    @Test void validaMotivoVersaoData() {
        for (var r : List.of(new ValidadeAssinaturaRequest(" ",0L,agora.plusDays(1)),new ValidadeAssinaturaRequest("x".repeat(501),0L,agora.plusDays(1)),new ValidadeAssinaturaRequest("ok",null,agora.plusDays(1)),new ValidadeAssinaturaRequest("ok",-1L,agora.plusDays(1)),new ValidadeAssinaturaRequest("ok",0L,null),new ValidadeAssinaturaRequest("ok",0L,agora),new ValidadeAssinaturaRequest("ok",0L,agora.minusNanos(1)))) status(422, () -> servico.ativar(20L,r));
        verifyNoInteractions(auditoria); assertEquals(StatusAssinatura.PENDENTE, assinatura.getStatus());
    }
    @Test void normalizaUtcERecusaInicioFuturo() {
        assinatura.setIniciaEm(agora.plusDays(1)); status(422, () -> servico.ativar(20L,validade())); assinatura.setIniciaEm(null);
        servico.ativar(20L,new ValidadeAssinaturaRequest("ok",0L,agora.plusDays(1).withOffsetSameInstant(ZoneOffset.ofHours(-3))));
        assertEquals(ZoneOffset.UTC,assinatura.getExpiraEm().getOffset());
    }
    @Test void permissaoAntesDeLookupERevogacaoRechecada() {
        when(autorizacao.exigirSuperadmin()).thenThrow(new ExcecaoApi(org.springframework.http.HttpStatus.FORBIDDEN,"negado"));
        status(403, () -> servico.ativar(999L,validade())); verifyNoInteractions(em,assinaturas,auditoria);
    }
    @Test void revogacaoDuranteAutorizacaoNegaAntesDoAlvo() { when(concessoes.bloquearPorUsuarioId(10L)).thenReturn(Optional.empty()); status(403, () -> servico.ativar(20L,validade())); verifyNoInteractions(assinaturas,auditoria); }
    @Test void usuarioDesativadoRechecado() { Usuario u = new Usuario(); u.setAtivo(false); when(em.find(Usuario.class,10L,LockModeType.PESSIMISTIC_WRITE)).thenReturn(u); status(403, () -> servico.ativar(20L,validade())); verifyNoInteractions(assinaturas); }
    @Test void revogacaoVisivelApenasAposRefreshTambemNega() {
        doAnswer(i -> { ((ConcessaoPlataforma) i.getArgument(0)).setAtiva(false); return null; })
                .when(em).refresh(any(ConcessaoPlataforma.class));
        status(403, () -> servico.ativar(20L,validade())); verifyNoInteractions(assinaturas,auditoria);
    }
    @Test void suspensaoRepetidaNaoAuditaDuasVezes() {
        assinatura.setStatus(StatusAssinatura.ATIVA);
        servico.suspender(20L,new AcaoAssinaturaRequest("Pausa",0L));
        status(409, () -> servico.suspender(20L,new AcaoAssinaturaRequest("Pausa",1L)));
        verify(auditoria,times(1)).save(any());
    }
    @Test void contextoUsaMesmoRelogioELimite() {
        assinatura.setStatus(StatusAssinatura.ATIVA);
        when(assinaturas.buscarPorEmpresaId(30L)).thenReturn(Optional.of(assinatura));
        assinatura.setExpiraEm(agora); assertFalse(regra.obterContexto(assinatura.getEmpresa()).acessoPermitido());
        assinatura.setExpiraEm(agora.plusNanos(1)); assertTrue(regra.obterContexto(assinatura.getEmpresa()).acessoPermitido());
    }
    @Test void falhaAuditoriaPropaga() { doThrow(new IllegalStateException("insert falhou")).when(auditoria).save(any()); assertThrows(IllegalStateException.class, () -> servico.ativar(20L,validade())); }
    @Test void acessoExclusivoNullLegadoEInicioFuturo() {
        assinatura.setStatus(StatusAssinatura.ATIVA); assertTrue(regra.acessoPermitido(assinatura,agora));
        assinatura.setExpiraEm(agora); assertFalse(regra.acessoPermitido(assinatura,agora));
        assinatura.setExpiraEm(agora.plusNanos(1)); assertTrue(regra.acessoPermitido(assinatura,agora));
        assinatura.setIniciaEm(agora.plusNanos(1)); assertFalse(regra.acessoPermitido(assinatura,agora));
    }
}

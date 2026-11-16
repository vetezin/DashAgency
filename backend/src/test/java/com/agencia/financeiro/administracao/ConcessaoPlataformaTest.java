package com.agencia.financeiro.administracao;

import com.agencia.financeiro.administracao.dao.*;
import com.agencia.financeiro.administracao.model.*;
import com.agencia.financeiro.administracao.service.ConcessaoPlataformaService;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import com.agencia.financeiro.usuario.model.Usuario;
import jakarta.persistence.*;
import java.util.Optional;
import org.junit.jupiter.api.*;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.*;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ConcessaoPlataformaTest {
    final EntityManager em = mock(EntityManager.class);
    final ConcessaoPlataformaRepository concessoes = mock(ConcessaoPlataformaRepository.class);
    final AuditoriaPlataformaRepository auditoria = mock(AuditoriaPlataformaRepository.class);
    final ConcessaoPlataformaService service = new ConcessaoPlataformaService(em, concessoes, auditoria);
    final Usuario usuario = new Usuario();

    @BeforeEach void preparar() {
        usuario.setId(7L);
        usuario.setAtivo(true);
        when(em.find(Usuario.class, 7L, LockModeType.PESSIMISTIC_WRITE)).thenReturn(usuario);
    }
    @AfterEach void limpar() { RequestContextHolder.resetRequestAttributes(); }

    @Test void primeiraConcessaoBloqueiaUsuarioAntesDaLinhaEAudita() {
        when(concessoes.bloquearPorUsuarioId(7L)).thenReturn(Optional.empty());
        service.conceder(7L, "operador:local", "Aprovacao independente 123");
        var ordem = inOrder(em, concessoes, auditoria);
        ordem.verify(em).find(Usuario.class, 7L, LockModeType.PESSIMISTIC_WRITE);
        ordem.verify(concessoes).bloquearPorUsuarioId(7L);
        ordem.verify(concessoes).saveAndFlush(argThat(c -> c.isAtiva() && c.getUsuario() == usuario));
        ordem.verify(auditoria).save(argThat(a -> a.getAcao().equals("conceder_superadmin")
                && a.getAtorUsuarioId() == null && a.getAtorOperacional().equals("operador:local")
                && a.getUsuarioAlvoId().equals(7L) && a.getAntes().get("ativa").equals(false)
                && a.getDepois().get("ativa").equals(true)));
    }

    @Test void revogaEReativaMesmaLinhaSemDuplicar() {
        var c = new ConcessaoPlataforma(); c.setUsuario(usuario); c.setAtiva(true);
        when(concessoes.bloquearPorUsuarioId(7L)).thenReturn(Optional.of(c));
        service.revogar(7L, "operador", "Revogacao aprovada");
        assertFalse(c.isAtiva());
        service.conceder(7L, "operador", "Nova aprovacao");
        assertTrue(c.isAtiva());
        verify(concessoes, times(2)).saveAndFlush(c);
        verify(auditoria, times(2)).save(any());
    }

    @Test void repeticoesNaoProduzemEventoDeSucesso() {
        when(concessoes.bloquearPorUsuarioId(7L)).thenReturn(Optional.empty());
        assertThrows(ExcecaoApi.class, () -> service.revogar(7L, "operador", "Sem concessao"));
        var c = new ConcessaoPlataforma(); c.setAtiva(true);
        when(concessoes.bloquearPorUsuarioId(7L)).thenReturn(Optional.of(c));
        assertThrows(ExcecaoApi.class, () -> service.conceder(7L, "operador", "Repeticao"));
        verifyNoInteractions(auditoria);
        verify(concessoes, never()).saveAndFlush(any());
    }

    @Test void entradasInvalidasNaoAcessamPersistencia() {
        for (String motivo : new String[]{null, " ", "x".repeat(501)})
            assertThrows(ExcecaoApi.class, () -> service.conceder(7L, "operador", motivo));
        for (String ator : new String[]{null, " ", "ator com espaco", "x".repeat(121)})
            assertThrows(ExcecaoApi.class, () -> service.revogar(7L, ator, "Motivo"));
        assertThrows(ExcecaoApi.class, () -> service.conceder(null, "operador", "Motivo"));
        verifyNoInteractions(em, concessoes, auditoria);
    }

    @Test void usuarioAusenteOuInativoNaoRecebeConcessao() {
        when(em.find(Usuario.class, 7L, LockModeType.PESSIMISTIC_WRITE)).thenReturn(null);
        assertThrows(ExcecaoApi.class, () -> service.conceder(7L, "operador", "Motivo"));
        when(em.find(Usuario.class, 7L, LockModeType.PESSIMISTIC_WRITE)).thenReturn(usuario);
        usuario.setAtivo(false);
        assertThrows(ExcecaoApi.class, () -> service.conceder(7L, "operador", "Motivo"));
        verifyNoInteractions(concessoes, auditoria);
    }

    @Test void usuarioInativoPodeTerConcessaoRevogada() {
        usuario.setAtivo(false);
        var c = new ConcessaoPlataforma(); c.setUsuario(usuario); c.setAtiva(true);
        when(concessoes.bloquearPorUsuarioId(7L)).thenReturn(Optional.of(c));
        service.revogar(7L, "operador", "Desligamento");
        assertFalse(c.isAtiva());
        verify(auditoria).save(any());
    }

    @Test void chamadaWebNaoPodeEscolherAtorOperacional() {
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));
        assertThrows(ExcecaoApi.class, () -> service.conceder(7L, "ator-forjado", "Motivo"));
        verifyNoInteractions(em, concessoes, auditoria);
    }

    @Test void falhaAuditoriaAcionaRollbackDoInterceptorSpring() {
        var transacoes = mock(org.springframework.transaction.PlatformTransactionManager.class);
        var status = mock(org.springframework.transaction.TransactionStatus.class);
        when(transacoes.getTransaction(any())).thenReturn(status);
        var factory = new org.springframework.aop.framework.ProxyFactory(service);
        factory.addAdvice(new org.springframework.transaction.interceptor.TransactionInterceptor(transacoes,
                new org.springframework.transaction.annotation.AnnotationTransactionAttributeSource()));
        var proxy = (ConcessaoPlataformaService) factory.getProxy();
        when(concessoes.bloquearPorUsuarioId(7L)).thenReturn(Optional.empty());
        when(auditoria.save(any())).thenThrow(new IllegalStateException("auditoria indisponivel"));
        assertThrows(IllegalStateException.class, () -> proxy.conceder(7L, "operador", "Motivo"));
        verify(transacoes).rollback(status);
        verify(transacoes, never()).commit(any());
    }

    @Test void falhaAuditoriaEscapaDaTransacao() throws Exception {
        when(concessoes.bloquearPorUsuarioId(7L)).thenReturn(Optional.empty());
        var falha = new IllegalStateException("auditoria indisponivel");
        when(auditoria.save(any())).thenThrow(falha);
        assertSame(falha, assertThrows(IllegalStateException.class, () -> service.conceder(7L, "operador", "Motivo")));
        // Contrato transacional, nao prova rollback real de banco.
        assertNotNull(ConcessaoPlataformaService.class.getAnnotation(Transactional.class));
    }
}

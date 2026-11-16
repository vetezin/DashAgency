package com.agencia.financeiro.administracao;

import com.agencia.financeiro.administracao.dao.ConcessaoPlataformaRepository;
import com.agencia.financeiro.administracao.model.ConcessaoPlataforma;
import com.agencia.financeiro.administracao.service.AutorizacaoPlataformaService;
import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AutorizacaoPlataformaTest {
    final ConcessaoPlataformaRepository concessoes = mock(ConcessaoPlataformaRepository.class);
    final AutorizacaoPlataformaService service = new AutorizacaoPlataformaService(new UsuarioAutenticadoService(), concessoes);

    @AfterEach void limpar() { SecurityContextHolder.clearContext(); }

    @Test void perfisLocaisEPerfilForjadoNaoConcedemCapacidade() {
        for (String perfil : new String[]{"owner", "admin", "member", "superadmin", "PLATAFORMA_SUPERADMIN"}) {
            sessao(perfil);
            assertThrows(ExcecaoApi.class, service::exigirSuperadmin);
        }
    }

    @Test void sessaoAnteriorPerdePermissaoNaProximaConsulta() {
        var ator = sessao("member");
        when(concessoes.buscarAtivaPorUsuarioId(7L)).thenReturn(Optional.of(new ConcessaoPlataforma()), Optional.empty());
        assertSame(ator, service.exigirSuperadmin());
        assertThrows(ExcecaoApi.class, service::exigirSuperadmin);
        verify(concessoes, times(2)).buscarAtivaPorUsuarioId(7L);
    }

    @Test void semSessaoNaoConsultaBanco() {
        assertThrows(ExcecaoApi.class, service::exigirSuperadmin);
        verifyNoInteractions(concessoes);
    }

    @Test void falhaBancoNaoViraPermissaoNemCredenciaisInvalidas() {
        sessao("owner");
        var falha = new org.springframework.dao.DataAccessResourceFailureException("indisponivel");
        when(concessoes.buscarAtivaPorUsuarioId(7L)).thenThrow(falha);
        assertSame(falha, assertThrows(org.springframework.dao.DataAccessException.class, service::exigirSuperadmin));
    }

    @Test void claimGlobalForjadaNaoConcedeMesmoComJwtAceitoPeloConversor() {
        var usuarios = mock(com.agencia.financeiro.usuario.service.UsuarioService.class);
        var usuario = new com.agencia.financeiro.usuario.model.Usuario();
        when(usuarios.buscarAtivoPorIdEEmpresa(7L, 99L)).thenReturn(Optional.of(usuario));
        var jwt = org.springframework.security.oauth2.jwt.Jwt.withTokenValue("fixture")
                .header("alg", "HS256").claim("user_id", 7L).claim("company_id", 99L)
                .claim("permissoes_plataforma", java.util.List.of("superadmin"))
                .claim("scope", "PLATAFORMA_SUPERADMIN").build();
        var autenticacao = new com.agencia.financeiro.autenticacao.seguranca.ConversorAutenticacaoUsuario(usuarios).convert(jwt);
        SecurityContextHolder.getContext().setAuthentication(autenticacao);
        assertThrows(ExcecaoApi.class, service::exigirSuperadmin);
        assertTrue(autenticacao.getAuthorities().stream().noneMatch(a -> a.getAuthority().contains("SUPERADMIN")));
    }

    @Test void idAusenteOuInvalidoFalhaFechado() {
        assertFalse(service.possuiSuperadmin(null));
        assertFalse(service.possuiSuperadmin(0L));
        assertFalse(service.possuiSuperadmin(-1L));
        verifyNoInteractions(concessoes);
    }

    private UsuarioAutenticado sessao(String perfil) {
        var ator = new UsuarioAutenticado(7L, 99L, perfil);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(ator, null, java.util.List.of()));
        return ator;
    }
}

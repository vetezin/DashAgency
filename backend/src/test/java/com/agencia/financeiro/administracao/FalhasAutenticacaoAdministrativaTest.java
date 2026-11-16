package com.agencia.financeiro.administracao;

import com.agencia.financeiro.administracao.controller.AdministracaoAssinaturaController;
import com.agencia.financeiro.administracao.dao.*;
import com.agencia.financeiro.administracao.model.ConcessaoPlataforma;
import com.agencia.financeiro.administracao.service.*;
import com.agencia.financeiro.assinatura.dao.AssinaturaRepository;
import com.agencia.financeiro.assinatura.service.AssinaturaService;
import com.agencia.financeiro.autenticacao.configuracao.ConfiguracaoSeguranca;
import com.agencia.financeiro.autenticacao.seguranca.*;
import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.empresa.dao.EmpresaRepository;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.usuario.dao.UsuarioRepository;
import com.agencia.financeiro.usuario.model.Usuario;
import com.agencia.financeiro.usuario.service.UsuarioService;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.*;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.*;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.SimpleTransactionStatus;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = AdministracaoAssinaturaController.class,
        properties = "app.security.jwt-secret-key=teste-falhas-chave-com-mais-de-32-bytes")
@Import({ConfiguracaoSeguranca.class, ConversorAutenticacaoUsuario.class, UsuarioService.class,
        AutorizadorAcessoEmpresa.class, AutorizacaoPlataformaService.class, UsuarioAutenticadoService.class,
        AdministracaoAssinaturaService.class, AssinaturaService.class,
        FalhasAutenticacaoAdministrativaTest.Transacoes.class})
class FalhasAutenticacaoAdministrativaTest {
    @org.springframework.boot.test.context.TestConfiguration @EnableTransactionManagement(proxyTargetClass = true)
    static class Transacoes {}
    @Autowired MockMvc mvc;
    @Autowired JwtEncoder encoder;
    @MockitoBean UsuarioRepository usuarios;
    @MockitoBean EmpresaRepository empresas;
    @MockitoBean AssinaturaRepository assinaturas;
    @MockitoBean ConcessaoPlataformaRepository concessoes;
    @MockitoBean AuditoriaPlataformaRepository auditoria;
    @MockitoBean EntityManager em;
    @MockitoBean AdministracaoConsultaService consultas;
    @MockitoBean PlatformTransactionManager transacoes;
    Usuario usuario;
    String token;

    @BeforeEach void preparar() {
        when(transacoes.getTransaction(any())).thenAnswer(inv -> new SimpleTransactionStatus());
        Empresa empresa = new Empresa(); empresa.setId(1L);
        usuario = new Usuario(); usuario.setId(10L); usuario.setEmpresa(empresa);
        when(usuarios.buscarAtivoPorId(10L)).thenReturn(Optional.of(usuario));
        token = token(10L, 1L);
    }

    String token(Object usuarioId, Object empresaId) {
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),
                JwtClaimsSet.builder().subject("10").issuedAt(Instant.now())
                        .expiresAt(Instant.now().plusSeconds(600)).claim("user_id", usuarioId)
                        .claim("company_id", empresaId).build())).getTokenValue();
    }

    @Test void bancoIndisponivelNaResolucaoDaIdentidadeRetorna503() throws Exception {
        when(usuarios.buscarAtivoPorId(10L)).thenThrow(new DataAccessResourceFailureException("segredo interno"));
        indisponivel();
    }

    @Test void aberturaDaTransacaoIndisponivelRetorna503() throws Exception {
        when(transacoes.getTransaction(any())).thenThrow(new CannotCreateTransactionException("segredo interno"));
        indisponivel();
        verifyNoInteractions(usuarios);
    }

    private void indisponivel() throws Exception {
        mvc.perform(get("/api/administracao/assinaturas").header("Authorization", "Bearer " + token))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.codigo").value("SERVICO_INDISPONIVEL"))
                .andExpect(jsonPath("$.detalhe").value("Servico de autenticacao indisponivel."));
        verifyNoInteractions(concessoes, assinaturas, consultas, auditoria, em);
    }

    @Test void credenciaisInvalidasContinuam401() throws Exception {
        for (String invalido : new String[]{"invalido", token("10", 1L), token(10L, 99L), token(0L, 1L)}) {
            mvc.perform(get("/api/administracao/assinaturas").header("Authorization", "Bearer " + invalido))
                    .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.codigo").doesNotExist());
        }
        // O repository real filtra ativo; ausencia representa usuario ausente ou inativo.
        when(usuarios.buscarAtivoPorId(10L)).thenReturn(Optional.empty());
        mvc.perform(get("/api/administracao/assinaturas").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(concessoes, assinaturas, consultas, auditoria);
    }

    @Test void falhaDeProgramacaoNaoViraCredencialInvalidaNemIndisponibilidade() {
        when(usuarios.buscarAtivoPorId(10L)).thenThrow(new IllegalStateException("defeito"));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class,
                () -> mvc.perform(get("/api/administracao/assinaturas")
                        .header("Authorization", "Bearer " + token)));
        verifyNoInteractions(concessoes, assinaturas, consultas, auditoria);
    }

    @Test void concessaoAusenteNoFiltroMantemCodigoESemAlvo() throws Exception {
        negarComando();
        verify(concessoes).buscarAtivaPorUsuarioId(10L);
        verifyNoInteractions(em);
    }

    @Test void identidadeValidaChegaAoControllerComConcessaoViva() throws Exception {
        prepararConcessao();
        mvc.perform(get("/api/administracao/assinaturas").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        verify(consultas).assinaturas(null, null, 1, 20);
    }

    @Test void concessaoRevogadaEntreFiltroEComando() throws Exception {
        ConcessaoPlataforma concessao = new ConcessaoPlataforma(); concessao.setAtiva(true);
        when(concessoes.buscarAtivaPorUsuarioId(10L)).thenReturn(Optional.of(concessao), Optional.empty());
        negarComando();
        verify(concessoes, times(2)).buscarAtivaPorUsuarioId(10L);
        verifyNoInteractions(em);
    }

    @Test void concessaoRevogadaAntesDoLock() throws Exception {
        prepararConcessao();
        when(concessoes.bloquearPorUsuarioId(10L)).thenReturn(Optional.empty());
        negarComando();
        verify(em).find(Usuario.class, 10L, LockModeType.PESSIMISTIC_WRITE);
        verify(concessoes).bloquearPorUsuarioId(10L);
    }

    @Test void concessaoRevogadaNoRefreshSobLock() throws Exception {
        ConcessaoPlataforma concessao = prepararConcessao();
        when(concessoes.bloquearPorUsuarioId(10L)).thenReturn(Optional.of(concessao));
        doAnswer(inv -> { concessao.setAtiva(false); return null; }).when(em).refresh(concessao);
        negarComando();
        verify(em).refresh(concessao);
    }

    private ConcessaoPlataforma prepararConcessao() {
        ConcessaoPlataforma concessao = new ConcessaoPlataforma(); concessao.setAtiva(true);
        when(concessoes.buscarAtivaPorUsuarioId(10L)).thenReturn(Optional.of(concessao));
        when(em.find(Usuario.class, 10L, LockModeType.PESSIMISTIC_WRITE)).thenReturn(usuario);
        return concessao;
    }

    private void negarComando() throws Exception {
        mvc.perform(post("/api/administracao/assinaturas/99/suspender")
                .header("Authorization", "Bearer " + token).contentType("application/json")
                .content("{\"motivo\":\"Revogacao concorrente\",\"versao\":0}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("PERMISSAO_PLATAFORMA_NEGADA"));
        verifyNoInteractions(assinaturas, auditoria, consultas);
    }
}

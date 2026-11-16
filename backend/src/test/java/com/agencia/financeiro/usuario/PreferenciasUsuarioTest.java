package com.agencia.financeiro.usuario;

import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.compartilhado.exception.TratadorExcecoesApi;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.usuario.controller.PreferenciasUsuarioController;
import com.agencia.financeiro.usuario.dao.UsuarioRepository;
import com.agencia.financeiro.usuario.model.Usuario;
import com.agencia.financeiro.usuario.service.UsuarioService;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PreferenciasUsuarioTest {
    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private MockMvc mvc;
    private Usuario usuario;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.standaloneSetup(new PreferenciasUsuarioController(
                new UsuarioService(usuarios), new UsuarioAutenticadoService()))
                .setControllerAdvice(new TratadorExcecoesApi()).build();
        Empresa empresa = new Empresa();
        empresa.setId(10L);
        usuario = new Usuario();
        usuario.setId(1L);
        usuario.setEmpresa(empresa);
        when(usuarios.buscarAtivoPorId(1L)).thenReturn(Optional.of(usuario));
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new UsuarioAutenticado(1L, 10L, "viewer"), null, List.of()));
    }

    @AfterEach
    void limparSessao() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void lePreferenciaClaraPadraoSemExporDadosDoUsuario() throws Exception {
        mvc.perform(get("/api/usuario/preferencias")).andExpect(status().isOk())
                .andExpect(content().string("{\"modo_escuro\":false}"));
        verify(usuarios).buscarAtivoPorId(1L);
        verify(usuarios, never()).save(any());
    }

    @Test
    void gravaAmbosTemasSemMutarEntidadeGerenciada() throws Exception {
        when(usuarios.atualizarPreferencias(eq(1L), eq(10L), anyBoolean(), any(OffsetDateTime.class)))
                .thenReturn(1);
        for (boolean escuro : new boolean[]{true, false}) {
            mvc.perform(put("/api/usuario/preferencias").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"modo_escuro\":" + escuro + ",\"usuario_id\":999,\"empresa_id\":999}"))
                    .andExpect(status().isOk())
                    .andExpect(content().string("{\"modo_escuro\":" + escuro + "}"));
            assertThat(usuario.isModoEscuro()).isFalse();
            assertThat(usuario.isAtivo()).isTrue();
        }
        verify(usuarios, never()).save(any());
        verify(usuarios, never()).saveAndFlush(any());
        verify(usuarios).atualizarPreferencias(eq(1L), eq(10L), eq(true), any(OffsetDateTime.class));
        verify(usuarios).atualizarPreferencias(eq(1L), eq(10L), eq(false), any(OffsetDateTime.class));
        verify(usuarios, never()).buscarAtivoPorId(999L);
    }

    @Test
    void rejeitaDesativacaoConcorrenteQuandoUpdateNaoAfetaLinhas() throws Exception {
        when(usuarios.atualizarPreferencias(eq(1L), eq(10L), eq(true), any(OffsetDateTime.class)))
                .thenReturn(0);
        mvc.perform(put("/api/usuario/preferencias").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"modo_escuro\":true}"))
                .andExpect(status().isUnauthorized());
        assertThat(usuario.isModoEscuro()).isFalse();
        verify(usuarios, never()).save(any());
        verify(usuarios, never()).saveAndFlush(any());
    }

    @Test
    void rejeitaBooleanoAusenteOuNuloSemGravar() throws Exception {
        for (String corpo : new String[]{"{}", "{\"modo_escuro\":null}"}) {
            mvc.perform(put("/api/usuario/preferencias").contentType(MediaType.APPLICATION_JSON).content(corpo))
                    .andExpect(status().isUnprocessableEntity());
        }
        verifyNoInteractions(usuarios);
    }

    @Test
    void rejeitaUsuarioAusenteOuInativoSemCriar() throws Exception {
        when(usuarios.buscarAtivoPorId(1L)).thenReturn(Optional.empty());
        verificarAcessoNegadoSemGravar();
    }

    @Test
    void rejeitaUsuarioDeOutraEmpresaSemGravar() throws Exception {
        usuario.getEmpresa().setId(20L);
        verificarAcessoNegadoSemGravar();
    }

    @Test
    void rejeitaSessaoAusenteSemConsultarUsuarios() throws Exception {
        SecurityContextHolder.clearContext();
        verificarAcessoNegadoSemGravar();
        verifyNoInteractions(usuarios);
    }

    private void verificarAcessoNegadoSemGravar() throws Exception {
        mvc.perform(get("/api/usuario/preferencias")).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/usuario/preferencias").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"modo_escuro\":true}"))
                .andExpect(status().isUnauthorized());
        verify(usuarios, never()).save(any());
    }
}

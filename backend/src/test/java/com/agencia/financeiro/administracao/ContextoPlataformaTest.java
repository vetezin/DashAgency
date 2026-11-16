package com.agencia.financeiro.administracao;

import com.agencia.financeiro.administracao.dao.ConcessaoPlataformaRepository;
import com.agencia.financeiro.administracao.model.ConcessaoPlataforma;
import com.agencia.financeiro.administracao.service.AutorizacaoPlataformaService;
import com.agencia.financeiro.assinatura.service.AssinaturaService;
import com.agencia.financeiro.autenticacao.service.*;
import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.empresa.service.EmpresaService;
import com.agencia.financeiro.plano.service.PlanoService;
import com.agencia.financeiro.usuario.model.Usuario;
import com.agencia.financeiro.usuario.service.UsuarioService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ContextoPlataformaTest {
    @Test void cadastroPublicoNaoConcedeMesmoComCamposGlobaisNoJson() throws Exception {
        var mapper = new com.fasterxml.jackson.databind.ObjectMapper()
                .disable(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        var pedido = mapper.readValue("""
                {"nome_empresa":"Tenant","nome_responsavel":"Pessoa","nome_usuario":"pessoa",
                 "email":"teste@local.test","senha":"senha-segura","superadmin":true,
                 "permissoes_plataforma":["superadmin"],"perfil":"superadmin"}
                """, com.agencia.financeiro.autenticacao.dto.CadastroEmpresaRequest.class);
        var usuarios = mock(UsuarioService.class);
        var empresas = mock(EmpresaService.class);
        var planos = mock(PlanoService.class);
        var assinaturas = mock(AssinaturaService.class);
        var concessoes = mock(ConcessaoPlataformaRepository.class);
        var sessao = new UsuarioAutenticadoService();
        var empresa = new Empresa(); empresa.setId(99L);
        var usuario = new Usuario(); usuario.setId(7L); usuario.setEmpresa(empresa);
        var plano = new com.agencia.financeiro.plano.model.Plano();
        var assinatura = new com.agencia.financeiro.assinatura.model.Assinatura(); assinatura.setId(3L);
        when(planos.buscarInicialAtivo()).thenReturn(plano);
        when(empresas.criarParaCadastro("Tenant")).thenReturn(empresa);
        when(usuarios.criarProprietario(eq(empresa), eq("Pessoa"), eq("pessoa"), eq("teste@local.test"), any())).thenReturn(usuario);
        when(assinaturas.criarInicial(empresa, plano)).thenReturn(assinatura);
        var service = new AutenticacaoService(usuarios, empresas, planos, assinaturas,
                mock(PasswordEncoder.class), mock(TokenJwtService.class), sessao,
                new AutorizacaoPlataformaService(sessao, concessoes));
        service.cadastrar(pedido);
        verifyNoInteractions(concessoes);
        assertEquals(com.agencia.financeiro.usuario.enums.PerfilUsuario.PROPRIETARIO, usuario.getPerfil());
    }

    @Test void contextoConsultaConcessaoVivaSemMudarPerfilOuAssinatura() {
        var usuarios = mock(UsuarioService.class);
        var sessao = mock(UsuarioAutenticadoService.class);
        var concessoes = mock(ConcessaoPlataformaRepository.class);
        var assinaturas = mock(AssinaturaService.class);
        var service = new AutenticacaoService(usuarios, mock(EmpresaService.class), mock(PlanoService.class),
                assinaturas, mock(PasswordEncoder.class), mock(TokenJwtService.class), sessao,
                new AutorizacaoPlataformaService(sessao, concessoes));
        var empresa = new Empresa(); empresa.setId(99L); empresa.setNome("Tenant");
        var usuario = new Usuario(); usuario.setId(7L); usuario.setEmpresa(empresa);
        when(sessao.exigirUsuarioAtual()).thenReturn(new UsuarioAutenticado(7L, 99L, "owner"));
        when(usuarios.buscarAtivoPorId(7L)).thenReturn(Optional.of(usuario));
        when(concessoes.buscarAtivaPorUsuarioId(7L)).thenReturn(Optional.of(new ConcessaoPlataforma()), Optional.empty());
        var global = service.obterUsuarioAtual();
        assertEquals(List.of("superadmin"), global.permissoesPlataforma());
        assertEquals(usuario.getPerfil().getValorExterno(), global.perfil());
        assertEquals(99L, global.empresa().id());
        assertNull(global.assinatura());
        assertEquals(List.of(), service.obterUsuarioAtual().permissoesPlataforma());
        verify(concessoes, times(2)).buscarAtivaPorUsuarioId(7L);
    }
}

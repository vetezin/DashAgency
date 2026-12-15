package com.agencia.financeiro.compartilhado.service;

import com.agencia.financeiro.assinatura.model.Assinatura;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.assinatura.dao.AssinaturaRepository;
import com.agencia.financeiro.assinatura.service.AssinaturaService;
import com.agencia.financeiro.autenticacao.dto.CadastroEmpresaRequest;
import com.agencia.financeiro.autenticacao.dto.AutenticacaoRequest;
import com.agencia.financeiro.autenticacao.service.AutenticacaoService;
import com.agencia.financeiro.autenticacao.service.TokenJwtService;
import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.empresa.dao.EmpresaRepository;
import com.agencia.financeiro.empresa.service.EmpresaService;
import com.agencia.financeiro.plano.dao.PlanoRepository;
import com.agencia.financeiro.plano.model.Plano;
import com.agencia.financeiro.plano.service.PlanoService;
import com.agencia.financeiro.usuario.dao.UsuarioRepository;
import com.agencia.financeiro.usuario.model.Usuario;
import com.agencia.financeiro.usuario.service.UsuarioService;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class CadastroDelegadoTest {
    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final EmpresaRepository empresas = mock(EmpresaRepository.class);
    private final PlanoRepository planos = mock(PlanoRepository.class);
    private final AssinaturaRepository assinaturas = mock(AssinaturaRepository.class);
    private final PasswordEncoder senhas = mock(PasswordEncoder.class);
    private final TokenJwtService tokens = mock(TokenJwtService.class);
    private final UsuarioService servicoUsuario = new UsuarioService(usuarios);
    private final AutenticacaoService servico = new AutenticacaoService(servicoUsuario,
            new EmpresaService(empresas, servicoUsuario, new UsuarioAutenticadoService()),
            new PlanoService(planos), new AssinaturaService(assinaturas), senhas, tokens,
            new UsuarioAutenticadoService());

    @Test
    void cadastroPersistePelosDonosComHashEFlushFinal() {
        when(planos.buscarPrimeiroAtivo()).thenReturn(Optional.of(new Plano()));
        when(senhas.encode("senha-segura")).thenReturn("hash");
        when(empresas.saveAndFlush(any())).thenAnswer(invocacao -> {
            Empresa empresa = invocacao.getArgument(0);
            empresa.setId(10L);
            return empresa;
        });
        when(usuarios.save(any())).thenAnswer(invocacao -> {
            Usuario usuario = invocacao.getArgument(0);
            usuario.setId(20L);
            return usuario;
        });
        when(assinaturas.saveAndFlush(any())).thenAnswer(invocacao -> {
            Assinatura assinatura = invocacao.getArgument(0);
            assinatura.setId(30L);
            return assinatura;
        });
        var resposta = servico.cadastrar(new CadastroEmpresaRequest(
                "Agencia", "Responsavel", "responsavel", "email@example.com", "senha-segura"));
        assertThat(resposta.empresaId()).isEqualTo(10L);
        assertThat(resposta.usuarioId()).isEqualTo(20L);
        assertThat(resposta.assinaturaId()).isEqualTo(30L);
        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).save(captor.capture());
        assertThat(captor.getValue().getHashSenha()).isEqualTo("hash");
        assertThat(captor.getValue().getEmpresa().getNome()).isEqualTo("Agencia");
        var ordem = inOrder(empresas, usuarios, assinaturas);
        ordem.verify(empresas).saveAndFlush(any());
        ordem.verify(usuarios).save(any());
        ordem.verify(assinaturas).saveAndFlush(any());
    }

    @Test
    void credenciaisAusentesInativasOuSenhaErradaSaoIndistinguiveis() {
        var requisicao = new AutenticacaoRequest("email@example.com", "senha-segura");
        assertCredenciaisInvalidas(requisicao);
        Usuario usuario = new Usuario();
        usuario.setHashSenha("hash");
        when(usuarios.buscarPorIdentificador("email@example.com")).thenReturn(Optional.of(usuario));
        assertCredenciaisInvalidas(requisicao);
        usuario.setAtivo(false);
        assertCredenciaisInvalidas(requisicao);
        verifyNoInteractions(tokens, empresas, planos, assinaturas);
    }

    private void assertCredenciaisInvalidas(AutenticacaoRequest requisicao) {
        assertThatThrownBy(() -> servico.autenticar(requisicao))
                .isInstanceOfSatisfying(ExcecaoApi.class,
                        excecao -> assertThat(excecao.getStatus().value()).isEqualTo(401))
                .hasMessage("Credenciais invalidas.");
    }
}

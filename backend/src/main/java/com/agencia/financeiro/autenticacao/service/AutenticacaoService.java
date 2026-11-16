package com.agencia.financeiro.autenticacao.service;

import com.agencia.financeiro.assinatura.service.AssinaturaService;
import com.agencia.financeiro.assinatura.model.Assinatura;
import com.agencia.financeiro.autenticacao.dto.AutenticacaoRequest;
import com.agencia.financeiro.autenticacao.dto.CadastroEmpresaRequest;
import com.agencia.financeiro.autenticacao.dto.AutenticacaoResponse;
import com.agencia.financeiro.autenticacao.dto.CadastroEmpresaResponse;
import com.agencia.financeiro.autenticacao.dto.UsuarioAtualResponse;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import com.agencia.financeiro.empresa.service.EmpresaService;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.plano.service.PlanoService;
import com.agencia.financeiro.plano.model.Plano;
import com.agencia.financeiro.usuario.service.UsuarioService;
import com.agencia.financeiro.usuario.model.Usuario;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AutenticacaoService {
    private final UsuarioService usuarios;
    private final EmpresaService empresas;
    private final PlanoService planos;
    private final AssinaturaService assinaturas;
    private final PasswordEncoder senhas;
    private final TokenJwtService tokens;
    private final UsuarioAutenticadoService usuarioAtual;
    private final com.agencia.financeiro.administracao.service.AutorizacaoPlataformaService plataforma;

    public AutenticacaoService(UsuarioService usuarios, EmpresaService empresas, PlanoService planos,
            AssinaturaService assinaturas, PasswordEncoder senhas, TokenJwtService tokens,
            UsuarioAutenticadoService usuarioAtual) {
        this(usuarios, empresas, planos, assinaturas, senhas, tokens, usuarioAtual, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public AutenticacaoService(UsuarioService usuarios, EmpresaService empresas, PlanoService planos,
            AssinaturaService assinaturas, PasswordEncoder senhas, TokenJwtService tokens,
            UsuarioAutenticadoService usuarioAtual,
            com.agencia.financeiro.administracao.service.AutorizacaoPlataformaService plataforma) {
        this.plataforma = plataforma;
        this.usuarios = usuarios;
        this.empresas = empresas;
        this.planos = planos;
        this.assinaturas = assinaturas;
        this.senhas = senhas;
        this.tokens = tokens;
        this.usuarioAtual = usuarioAtual;
    }

    public AutenticacaoResponse autenticar(AutenticacaoRequest requisicao) {
        Usuario usuario = usuarios.buscarPorIdentificador(requisicao.identificador()).orElseThrow(this::credenciaisInvalidas);
        if (!usuario.isAtivo() || requisicao.senha().getBytes(StandardCharsets.UTF_8).length > 72
                || !senhas.matches(requisicao.senha(), usuario.getHashSenha())) {
            throw credenciaisInvalidas();
        }
        return new AutenticacaoResponse(tokens.emitir(usuario), "bearer", montarResposta(usuario));
    }

    @Transactional
    public CadastroEmpresaResponse cadastrar(CadastroEmpresaRequest requisicao) {
        usuarios.validarDisponibilidade(requisicao.email(), requisicao.nomeUsuario());
        Plano plano = planos.buscarInicialAtivo();
        Empresa empresa = empresas.criarParaCadastro(requisicao.nomeEmpresa());
        Usuario usuario = usuarios.criarProprietario(empresa, requisicao.nomeResponsavel(),
                requisicao.nomeUsuario(), requisicao.email(), senhas.encode(requisicao.senha()));
        Assinatura assinatura = assinaturas.criarInicial(empresa, plano);
        return new CadastroEmpresaResponse(empresa.getId(), usuario.getId(), assinatura.getId(),
            "pendente", "Conta criada com sucesso. Aguarde a ativacao manual da assinatura.");
    }

    public UsuarioAtualResponse obterUsuarioAtual() {
        Long id = usuarioAtual.exigirUsuarioAtual().usuarioId();
        return montarResposta(usuarios.buscarAtivoPorId(id).orElseThrow(this::credenciaisInvalidas));
    }

    private UsuarioAtualResponse montarResposta(Usuario usuario) {
        Empresa empresa = usuario.getEmpresa();
        AssinaturaService.ContextoAssinatura contexto = assinaturas.obterContexto(empresa);
        UsuarioAtualResponse.ContextoAssinatura assinatura = contexto == null ? null
                : new UsuarioAtualResponse.ContextoAssinatura(contexto.id(), contexto.status(),
                    contexto.planoId(), contexto.codigoPlano(), contexto.nomePlano(), contexto.expiraEm(),
                    contexto.acessoPermitido());
        return new UsuarioAtualResponse(usuario.getId(), usuario.getNome(), usuario.getNomeUsuario(), usuario.getEmail(),
            usuario.isAtivo(), usuario.getPerfil().getValorExterno(), new UsuarioAtualResponse.ContextoEmpresa(
                empresa.getId(), empresa.getNome(), empresa.getStatus().getValorExterno()), assinatura,
            plataforma != null && plataforma.possuiSuperadmin(usuario.getId())
                ? java.util.List.of("superadmin") : java.util.List.of());
    }

    private ExcecaoApi credenciaisInvalidas() {
        return new ExcecaoApi(HttpStatus.UNAUTHORIZED, "Credenciais invalidas.");
    }
}

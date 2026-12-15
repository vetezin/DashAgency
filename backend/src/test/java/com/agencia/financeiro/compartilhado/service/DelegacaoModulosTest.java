package com.agencia.financeiro.compartilhado.service;

import com.agencia.financeiro.assinatura.dao.AssinaturaRepository;
import com.agencia.financeiro.assinatura.enums.StatusAssinatura;
import com.agencia.financeiro.assinatura.model.Assinatura;
import com.agencia.financeiro.assinatura.service.AssinaturaService;
import com.agencia.financeiro.autenticacao.seguranca.ConversorAutenticacaoUsuario;
import com.agencia.financeiro.autenticacao.seguranca.UsuarioAutenticado;
import com.agencia.financeiro.autenticacao.service.UsuarioAutenticadoService;
import com.agencia.financeiro.categoria.dao.CategoriaRepository;
import com.agencia.financeiro.categoria.service.CategoriaService;
import com.agencia.financeiro.cliente.dao.ClienteRepository;
import com.agencia.financeiro.cliente.service.ClienteService;
import com.agencia.financeiro.compartilhado.model.TotaisLancamentos;
import com.agencia.financeiro.despesa.dao.DespesaRepository;
import com.agencia.financeiro.despesa.service.DespesaConsultaService;
import com.agencia.financeiro.despesa.service.DespesaService;
import com.agencia.financeiro.empresa.dao.EmpresaRepository;
import com.agencia.financeiro.empresa.enums.StatusEmpresa;
import com.agencia.financeiro.empresa.service.EmpresaService;
import com.agencia.financeiro.plano.dao.PlanoRepository;
import com.agencia.financeiro.plano.model.Plano;
import com.agencia.financeiro.plano.service.PlanoService;
import com.agencia.financeiro.projeto.dao.ColunaKanbanRepository;
import com.agencia.financeiro.projeto.dao.ProjetoRepository;
import com.agencia.financeiro.servico.dao.ServicoRepository;
import com.agencia.financeiro.projeto.service.ProjetoService;
import com.agencia.financeiro.receita.dao.ReceitaRepository;
import com.agencia.financeiro.receita.service.ReceitaConsultaService;
import com.agencia.financeiro.receita.service.ReceitaService;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.jwt.Jwt;
import com.agencia.financeiro.saude.controller.SaudeController;
import com.agencia.financeiro.saude.service.SaudeService;
import com.agencia.financeiro.usuario.dao.UsuarioRepository;
import com.agencia.financeiro.usuario.model.Usuario;
import com.agencia.financeiro.usuario.service.UsuarioService;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class DelegacaoModulosTest {
    @Test
    void preservaRespostasSaudePorService() {
        SaudeController controlador = new SaudeController(new SaudeService());
        assertThat(controlador.obterInicio()).containsEntry("mensagem", "API do painel financeiro disponivel");
        assertThat(controlador.verificarSaude()).containsEntry("status", "ok");
    }

    @Test
    void disponibilidadeConsideraColisaoCruzadaDeIdentificadores() {
        UsuarioRepository repositorio = mock(UsuarioRepository.class);
        when(repositorio.buscarPorIdentificador("email@example.com")).thenReturn(Optional.of(new Usuario()));
        assertThatThrownBy(() -> new UsuarioService(repositorio)
                .validarDisponibilidade("email@example.com", "outro"))
                .isInstanceOf(ExcecaoApi.class)
                .hasMessage("Ja existe um usuario cadastrado com este e-mail.");
    }

    @Test
    void desativaSomenteUsuariosDaEmpresaInformada() {
        UsuarioRepository repositorio = mock(UsuarioRepository.class);
        Usuario usuario = new Usuario();
        when(repositorio.buscarPorEmpresaId(10L)).thenReturn(List.of(usuario));
        new UsuarioService(repositorio).desativarPorEmpresa(10L);
        assertThat(usuario.isAtivo()).isFalse();
        verify(repositorio).buscarPorEmpresaId(10L);
    }

    @Test
    void criaProprietarioComEmpresaEHashSemAlterarPerfilPadrao() {
        UsuarioRepository repositorio = mock(UsuarioRepository.class);
        when(repositorio.save(any())).thenAnswer(invocacao -> invocacao.getArgument(0));
        Empresa empresa = new Empresa();
        Usuario usuario = new UsuarioService(repositorio).criarProprietario(
                empresa, "Responsavel", "responsavel", "email@example.com", "hash-seguro");
        assertThat(usuario.getEmpresa()).isSameAs(empresa);
        assertThat(usuario.getNome()).isEqualTo("Responsavel");
        assertThat(usuario.getNomeUsuario()).isEqualTo("responsavel");
        assertThat(usuario.getEmail()).isEqualTo("email@example.com");
        assertThat(usuario.getHashSenha()).isEqualTo("hash-seguro");
        assertThat(usuario.getPerfil().getValorExterno()).isEqualTo("proprietario");
    }

    @Test
    void planoInicialAusentePreservaConflito() {
        var planos = mock(PlanoRepository.class);
        assertThatThrownBy(() -> new PlanoService(planos).buscarInicialAtivo())
                .isInstanceOfSatisfying(ExcecaoApi.class, excecao -> assertThat(excecao.getStatus().value()).isEqualTo(409))
                .hasMessage("Nenhum plano ativo disponivel para cadastro inicial.");
    }

    @Test
    void assinaturaInformaAcessoSemBloquearResposta() {
        var repositorio = mock(AssinaturaRepository.class);
        var servico = new AssinaturaService(repositorio);
        Empresa empresa = new Empresa();
        empresa.setId(10L);
        var plano = new Plano();
        var assinatura = new Assinatura();
        assinatura.setEmpresa(empresa);
        assinatura.setPlano(plano);
        when(repositorio.buscarPorEmpresaId(10L)).thenReturn(Optional.of(assinatura));
        assertThat(servico.obterContexto(empresa).acessoPermitido()).isFalse();
        empresa.setStatus(StatusEmpresa.ATIVA);
        assinatura.setStatus(StatusAssinatura.ATIVA);
        assertThat(servico.obterContexto(empresa).acessoPermitido()).isTrue();
        assinatura.setExpiraEm(OffsetDateTime.now().minusDays(1));
        assertThat(servico.obterContexto(empresa).acessoPermitido()).isFalse();
    }

    @Test
    void assinaturaInicialMantemFlushEDadosDosDonos() {
        var repositorio = mock(AssinaturaRepository.class);
        when(repositorio.saveAndFlush(any())).thenAnswer(invocacao -> invocacao.getArgument(0));
        Empresa empresa = new Empresa();
        var plano = new Plano();
        var assinatura = new AssinaturaService(repositorio)
                .criarInicial(empresa, plano);
        assertThat(assinatura.getEmpresa()).isSameAs(empresa);
        assertThat(assinatura.getPlano()).isSameAs(plano);
        assertThat(assinatura.getStatus().getValorExterno()).isEqualTo("pendente");
        verify(repositorio).saveAndFlush(assinatura);
    }

    @Test
    void grafoDeServicesInicializaSemCicloEConsultaTotaisPelosDonos() {
        try (var contexto = new AnnotationConfigApplicationContext()) {
            var receitas = mock(ReceitaRepository.class);
            var despesas = mock(DespesaRepository.class);
            var categorias = mock(CategoriaRepository.class);
            contexto.registerBean(UsuarioRepository.class, () -> mock(UsuarioRepository.class));
            contexto.registerBean(EmpresaRepository.class,
                    () -> mock(EmpresaRepository.class));
            contexto.registerBean(ClienteRepository.class,
                    () -> mock(ClienteRepository.class));
            contexto.registerBean(ProjetoRepository.class,
                    () -> mock(ProjetoRepository.class));
            contexto.registerBean(ColunaKanbanRepository.class, () -> mock(ColunaKanbanRepository.class));
            contexto.registerBean(ServicoRepository.class, () -> mock(ServicoRepository.class));
            contexto.registerBean(ReceitaRepository.class, () -> receitas);
            contexto.registerBean(com.agencia.financeiro.orcamento.dao.OrcamentoRepository.class,
                    () -> mock(com.agencia.financeiro.orcamento.dao.OrcamentoRepository.class));
            contexto.registerBean(DespesaRepository.class, () -> despesas);
            contexto.registerBean(CategoriaRepository.class, () -> categorias);
            contexto.register(UsuarioService.class,
                    UsuarioAutenticadoService.class,
                    EmpresaService.class,
                    ClienteService.class,
                    ProjetoService.class,
                    CategoriaService.class,
                    ReceitaService.class,
                    DespesaService.class,
                    ReceitaConsultaService.class,
                    DespesaConsultaService.class);
            contexto.refresh();
            var totais = mock(TotaisLancamentos.class);
            when(totais.getQuantidadeLancamentos()).thenReturn(7L);
            when(totais.getValorTotal()).thenReturn(new BigDecimal("55.50"));
            when(receitas.calcularTotaisPorCategoria(10L, 30L)).thenReturn(totais);
            when(despesas.calcularTotaisPorCategoria(10L, 30L)).thenReturn(totais);
            assertThat(contexto.getBean(ReceitaConsultaService.class)
                    .calcularTotaisPorCategoria(10L, 30L).getQuantidadeLancamentos()).isEqualTo(7L);
            assertThat(contexto.getBean(DespesaConsultaService.class)
                    .calcularTotaisPorCategoria(10L, 30L).getValorTotal()).isEqualByComparingTo("55.50");
            verify(receitas).calcularTotaisPorCategoria(10L, 30L);
            verify(despesas).calcularTotaisPorCategoria(10L, 30L);
        }
    }

    @Test
    void conversorJwtConfereEmpresaEPerfilAtualPeloService() {
        UsuarioRepository repositorio = mock(UsuarioRepository.class);
        Usuario usuario = new Usuario();
        Empresa empresa = new Empresa();
        empresa.setId(10L);
        usuario.setEmpresa(empresa);
        when(repositorio.buscarAtivoPorId(1L)).thenReturn(Optional.of(usuario));
        var conversor = new ConversorAutenticacaoUsuario(
                new UsuarioService(repositorio));
        var jwt = Jwt.withTokenValue("teste")
                .header("alg", "HS256").subject("1").claim("user_id", 1L).claim("company_id", 10L).build();
        var autenticacao = conversor.convert(jwt);
        assertThat(autenticacao.getPrincipal()).isEqualTo(
                new UsuarioAutenticado(1L, 10L, "owner"));
        empresa.setId(99L);
        assertThatThrownBy(() -> conversor.convert(jwt))
                .isInstanceOfSatisfying(OAuth2AuthenticationException.class,
                        excecao -> assertThat(excecao.getError().getErrorCode()).isEqualTo("invalid_token"));
    }

    @Test
    void buscaAtivaRejeitaEmpresaDiferenteSemExporUsuario() {
        UsuarioRepository repositorio = mock(UsuarioRepository.class);
        Empresa empresa = new Empresa();
        empresa.setId(11L);
        Usuario usuario = new Usuario();
        usuario.setEmpresa(empresa);
        when(repositorio.buscarAtivoPorId(1L)).thenReturn(Optional.of(usuario));
        assertThat(new UsuarioService(repositorio).buscarAtivoPorIdEEmpresa(1L, 10L)).isEmpty();
    }
}

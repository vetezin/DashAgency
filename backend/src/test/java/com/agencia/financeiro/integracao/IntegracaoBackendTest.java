package com.agencia.financeiro.integracao;

import com.fasterxml.jackson.databind.JsonNode;
import com.agencia.financeiro.empresa.model.Empresa;
import com.agencia.financeiro.orcamento.model.Orcamento;
import com.agencia.financeiro.receita.model.Receita;
import jakarta.persistence.EntityManager;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@EnabledIfEnvironmentVariable(named = "TEST_DATABASE_URL", matches = ".+")
class IntegracaoBackendTest {
    @Autowired TestRestTemplate http;
    @Autowired JdbcTemplate bancoDados;
    @Autowired JwtEncoder codificadorJwt;
    @Autowired EntityManager entidades;
    @Autowired PlatformTransactionManager transacoes;

    @DynamicPropertySource
    static void configurarAmbiente(DynamicPropertyRegistry registro) {
        registro.add("SPRING_DATASOURCE_URL", () -> System.getenv("TEST_DATABASE_URL"));
        registro.add("SPRING_DATASOURCE_USERNAME", () -> System.getenv("TEST_DATABASE_USERNAME"));
        registro.add("SPRING_DATASOURCE_PASSWORD", () -> System.getenv("TEST_DATABASE_PASSWORD"));
        registro.add("app.security.jwt-secret-key", () -> "integration-only-secret-at-least-32-bytes");
    }

    @Test
    void validaSaudeDocumentacaoELimiteAutenticacao() {
        assertThat(chamar(HttpMethod.GET, "/api/saude", null, null, 200).get("status").asText()).isEqualTo("ok");
        assertThat(chamar(HttpMethod.GET, "/api/health", null, null, 200).get("status").asText()).isEqualTo("ok");
        chamar(HttpMethod.GET, "/", null, null, 200);
        JsonNode documentacao = chamar(HttpMethod.GET, "/openapi.json", null, null, 200);
        assertThat(documentacao.get("paths").has("/api/receitas")).isTrue();
        assertThat(documentacao.get("paths").has("/api/clients")).isFalse();
        assertThat(documentacao.get("paths").has("/api/receitas/groups/{grupoId}")).isFalse();
        JsonNode esquemas = documentacao.get("components").get("schemas");
        assertThat(esquemas.get("ProjetoRequest").get("properties").has("cliente_id")).isTrue();
        assertThat(esquemas.get("AutenticacaoResponse").get("properties").has("token_acesso")).isTrue();
        assertThat(esquemas.get("ReceitaResponse").get("properties").get("valor").get("type").asText()).isEqualTo("string");
        assertThat(esquemas.get("CadastroEmpresaRequest").get("properties").has("password_within_bcrypt_limit")).isFalse();
        assertThat(documentacao.get("components").get("securitySchemes").get("autenticacaoBearer").get("scheme").asText()).isEqualTo("bearer");
        assertThat(documentacao.get("paths").get("/api/receitas").get("get").get("security").get(0).has("autenticacaoBearer")).isTrue();
        chamar(HttpMethod.GET, "/api/clientes", null, null, 401);
        chamar(HttpMethod.GET, "/api/clientes", "invalid.jwt.token", null, 401);
        chamar(HttpMethod.POST, "/api/autenticacao/entrar", null, Map.of("identifier", "nobody", "password", "wrong"), 401);
        chamar(HttpMethod.POST, "/api/autenticacao/cadastrar-empresa", null, Map.of(), 422);
    }

    @Test
    void preservaCaminhosEParametrosUsadosPeloFrontend() {
        Sessao sessao = cadastrarComAssinaturaAtiva();
        criarCliente(sessao);

        assertThat(chamar(HttpMethod.GET, "/api/auth/me", sessao.token(), null, 200).get("id").asLong())
            .isEqualTo(sessao.usuarioId());
        assertThat(chamar(HttpMethod.GET, "/api/clients?search=Inexistente", sessao.token(), null, 200).get("itens").size())
            .isZero();
        assertThat(chamar(HttpMethod.GET, "/api/clients", sessao.token(), null, 200).get("itens").size()).isEqualTo(1);
    }

    @Test
    void autenticacaoPreservaEmailLegadoESenhasBcrypt() {
        Sessao sessao = cadastrar();
        JsonNode usuarioAtual = chamar(HttpMethod.GET, "/api/autenticacao/usuario-atual", sessao.token(), null, 200);
        assertThat(usuarioAtual.get("ativo").asBoolean()).isTrue();
        assertThat(usuarioAtual.get("assinatura").get("acesso_ativo").asBoolean()).isFalse();
        assertThat(usuarioAtual.get("perfil").asText()).isEqualTo("proprietario");
        String hashFormatoPython = new BCryptPasswordEncoder().encode("admin").replaceFirst("^\\$2a\\$", "\\$2b\\$");
        bancoDados.update("update usuarios set hash_senha = ? where id = ?", hashFormatoPython, sessao.usuarioId());
        JsonNode autenticacao = chamar(HttpMethod.POST, "/api/autenticacao/entrar", null,
            Map.of("email", sessao.email().toUpperCase(), "password", "admin"), 200);
        assertThat(autenticacao.has("token_acesso")).isTrue();
        chamar(HttpMethod.POST, "/api/autenticacao/entrar", null,
            Map.of("identifier", sessao.email(), "password", "wrong"), 401);
        chamar(HttpMethod.POST, "/api/autenticacao/cadastrar-empresa", null,
            Map.of("company_name", "Teste", "user_name", "Teste", "username", "testlongpassword",
                "email", "testlongpassword@example.com", "password", "Ã¡".repeat(40)), 422);
    }

    @Test
    void cadastrosPreservamPadroesRestricoesEVinculos() {
        Sessao sessao = cadastrarComAssinaturaAtiva();
        JsonNode cliente = criarCliente(sessao);
        long clienteId = cliente.get("id").asLong();
        assertThat(cliente.get("ativo").asBoolean()).isTrue();
        assertThat(chamar(HttpMethod.GET, "/api/clientes?busca=ClienteInexistente", sessao.token(), null, 200).get("itens").size()).isZero();
        chamar(HttpMethod.GET, "/api/clientes/" + clienteId, sessao.token(), null, 200);
        chamar(HttpMethod.PUT, "/api/clientes/" + clienteId, sessao.token(), dadosCliente("Cliente Editado"), 200);
        chamar(HttpMethod.PATCH, "/api/clientes/" + clienteId + "/status", sessao.token(), Map.of("is_active", false), 200);
        assertThat(chamar(HttpMethod.GET, "/api/clientes?status=inactive", sessao.token(), null, 200).get("itens").size()).isEqualTo(1);
        chamar(HttpMethod.PATCH, "/api/clientes/" + clienteId + "/status", sessao.token(), Map.of("is_active", true), 200);
        JsonNode projeto = criarProjeto(sessao, clienteId);
        long projetoId = projeto.get("id").asLong();
        assertThat(projeto.get("status").asText()).isEqualTo("planejado");
        assertThat(projeto.get("receita_prevista").isTextual()).isTrue();
        chamar(HttpMethod.GET, "/api/projetos/" + projetoId, sessao.token(), null, 200);
        chamar(HttpMethod.PUT, "/api/projetos/" + projetoId, sessao.token(),
            Map.of("client_id", clienteId, "name", "Projeto Editado", "expected_revenue", "150.25",
                "expected_cost", "10.00", "description", "Teste"), 200);
        chamar(HttpMethod.PATCH, "/api/projetos/" + projetoId + "/status", sessao.token(), Map.of("status", "active"), 200);
        chamar(HttpMethod.DELETE, "/api/clientes/" + clienteId, sessao.token(), null, 409);
        JsonNode categoria = criarCategoria(sessao, "revenue");
        long categoriaId = categoria.get("id").asLong();
        chamar(HttpMethod.GET, "/api/categorias/" + categoriaId, sessao.token(), null, 200);
        chamar(HttpMethod.PUT, "/api/categorias/" + categoriaId, sessao.token(),
            Map.of("name", "Categoria Editada", "type", "revenue"), 200);
        chamar(HttpMethod.PATCH, "/api/categorias/" + categoriaId + "/status", sessao.token(), Map.of("is_active", false), 200);
        assertThat(chamar(HttpMethod.GET, "/api/categorias?status=inactive&tipo=revenue", sessao.token(), null, 200).get("itens").size())
            .isEqualTo(1);
        chamar(HttpMethod.DELETE, "/api/categorias/" + categoriaId, sessao.token(), null, 204);
        chamar(HttpMethod.DELETE, "/api/projetos/" + projetoId, sessao.token(), null, 204);
        chamar(HttpMethod.DELETE, "/api/clientes/" + clienteId, sessao.token(), null, 204);
        chamar(HttpMethod.GET, "/api/clientes/" + clienteId, sessao.token(), null, 404);
    }

    @Test
    void financeiroPreservaValoresDatasTotaisEGrupos() {
        Sessao sessao = cadastrarComAssinaturaAtiva();
        long projetoId = criarProjeto(sessao, criarCliente(sessao).get("id").asLong()).get("id").asLong();
        for (String tipo : new String[] {"revenue", "expense"}) {
            String caminho = tipo.equals("revenue") ? "/api/receitas" : "/api/despesas";
            long categoriaId = criarCategoria(sessao, tipo).get("id").asLong();
            JsonNode parcelas = chamar(HttpMethod.POST, caminho, sessao.token(), Map.of(
                "project_id", projetoId, "category_id", categoriaId, "total_amount", "100.00",
                "due_date", "2028-01-31", "installment_count", 3, "description", "Contrato mensal"), 201);
            assertThat(parcelas.size()).isEqualTo(3);
            assertThat(parcelas.get(0).get("valor").asText()).isEqualTo("33.34");
            assertThat(parcelas.get(1).get("data_vencimento").asText()).isEqualTo("2028-02-29");
            assertThat(parcelas.get(2).get("data_vencimento").asText()).isEqualTo("2028-03-31");
            BigDecimal total = BigDecimal.ZERO;
            for (JsonNode parcela : parcelas) {
                assertThat(parcela.get("valor").isTextual()).isTrue();
                total = total.add(new BigDecimal(parcela.get("valor").asText()));
            }
            assertThat(total).isEqualByComparingTo("100.00");
            JsonNode totaisCategoria = chamar(HttpMethod.GET, "/api/categorias/" + categoriaId, sessao.token(), null, 200);
            assertThat(totaisCategoria.get("quantidade_lancamentos").asInt()).isEqualTo(3);
            assertThat(new BigDecimal(totaisCategoria.get("valor_total").asText())).isEqualByComparingTo("100.00");
            chamar(HttpMethod.DELETE, "/api/categorias/" + categoriaId, sessao.token(), null, 409);
            chamar(HttpMethod.GET, caminho + "?busca=Contrato&projeto_id=" + projetoId + "&categoria_id=" + categoriaId
                + "&status=pending", sessao.token(), null, 200);
            long id = parcelas.get(0).get("id").asLong();
            chamar(HttpMethod.GET, caminho + "/" + id, sessao.token(), null, 200);
            String statusLiquidado = tipo.equals("revenue") ? "received" : "paid";
            chamar(HttpMethod.PUT, caminho + "/" + id, sessao.token(), Map.of("project_id", projetoId,
                "category_id", categoriaId, "amount", "40.00", "due_date", "2028-02-01",
                "status", statusLiquidado, "description", "Contrato editado"), 200);
            chamar(HttpMethod.PATCH, caminho + "/" + id + "/status", sessao.token(), Map.of("status", "cancelled"), 200);
            chamar(HttpMethod.DELETE, caminho + "/grupos/" + parcelas.get(0).get("grupo_parcelamento_id").asText(),
                sessao.token(), null, 204);
            chamar(HttpMethod.GET, caminho + "/" + id, sessao.token(), null, 404);
        }
    }

    @Test
    void isolamentoERevogacaoPerfilValemParaTokensExistentes() {
        Sessao proprietario = cadastrarComAssinaturaAtiva();
        Sessao usuarioExterno = cadastrarComAssinaturaAtiva();
        JsonNode cliente = criarCliente(proprietario);
        long projetoId = criarProjeto(proprietario, cliente.get("id").asLong()).get("id").asLong();
        long categoriaId = criarCategoria(proprietario, "revenue").get("id").asLong();
        chamar(HttpMethod.GET, "/api/clientes/" + cliente.get("id").asLong(), usuarioExterno.token(), null, 404);
        chamar(HttpMethod.POST, "/api/projetos", usuarioExterno.token(),
            Map.of("client_id", cliente.get("id").asLong(), "name", "Projeto externo"), 422);
        chamar(HttpMethod.POST, "/api/receitas", usuarioExterno.token(), Map.of("project_id", projetoId,
            "category_id", categoriaId, "total_amount", "10.00", "due_date", "2028-01-01",
            "description", "Tentativa externa"), 422);
        assertThat(chamar(HttpMethod.GET, "/api/clientes", usuarioExterno.token(), null, 200).get("itens").size()).isZero();
        bancoDados.update("update usuarios set perfil = 'membro' where id = ?", proprietario.usuarioId());
        chamar(HttpMethod.GET, "/api/clientes", proprietario.token(), null, 200);
        chamar(HttpMethod.POST, "/api/clientes", proprietario.token(), dadosCliente("Outro Cliente"), 403);
        chamar(HttpMethod.POST, "/api/receitas", proprietario.token(), Map.of("project_id", projetoId,
            "category_id", categoriaId, "total_amount", "10.00", "due_date", "2028-01-01", "description", "Negado"), 403);
        chamar(HttpMethod.DELETE, "/api/empresas/atual", proprietario.token(), null, 403);
        bancoDados.update("update usuarios set ativo = false where id = ?", proprietario.usuarioId());
        chamar(HttpMethod.GET, "/api/clientes", proprietario.token(), null, 401);
    }

    @Test
    void desativacaoProprietarioInvalidaSessaoEValidaPerfilEmpresa() {
        Sessao proprietario = cadastrar();
        chamar(HttpMethod.GET, "/api/empresas/atual", proprietario.token(), null, 200);
        chamar(HttpMethod.PUT, "/api/empresas/atual", proprietario.token(), Map.of("name", "Agencia Atualizada",
            "cnpj", gerarCnpjTeste(proprietario.usuarioId()), "email", "teste@example.com", "phone", "(11) 99999-9999",
            "address", "Rua de Teste, 100", "website", "empresa.com.br", "timezone", "America/Sao_Paulo"), 200);
        chamar(HttpMethod.DELETE, "/api/empresas/atual", proprietario.token(), null, 204);
        chamar(HttpMethod.GET, "/api/autenticacao/usuario-atual", proprietario.token(), null, 401);
    }

    @Test
    void falhaNaSegundaParcelaDesfazPrimeiraParcela() {
        Sessao sessao = cadastrarComAssinaturaAtiva();
        long projetoId = criarProjeto(sessao, criarCliente(sessao).get("id").asLong()).get("id").asLong();
        long categoriaId = criarCategoria(sessao, "revenue").get("id").asLong();
        Long quantidadeAnterior = bancoDados.queryForObject("select count(*) from receitas", Long.class);
        bancoDados.execute("""
            create function rejeitar_parcela_teste() returns trigger language plpgsql as $$
            begin
                if NEW.descricao = 'teste-de-reversao' and NEW.numero_parcela = 2 then
                    raise exception 'Falha sintetica para teste de transacao';
                end if;
                return NEW;
            end $$
            """);
        bancoDados.execute("""
            create trigger rejeitar_parcela_teste before insert on receitas
            for each row execute function rejeitar_parcela_teste()
            """);
        try {
            ResponseEntity<JsonNode> resposta = executarRequisicao(HttpMethod.POST, "/api/receitas", sessao.token(), Map.of(
                "project_id", projetoId, "category_id", categoriaId, "total_amount", "100.00",
                "due_date", "2028-01-31", "installment_count", 3, "description", "teste-de-reversao"));
            assertThat(resposta.getStatusCode().isError()).isTrue();
            assertThat(bancoDados.queryForObject("select count(*) from receitas", Long.class)).isEqualTo(quantidadeAnterior);
        } finally {
            bancoDados.execute("drop trigger rejeitar_parcela_teste on receitas");
            bancoDados.execute("drop function rejeitar_parcela_teste()");
        }
    }

    @Test
    void filtrosNulosEValoresInvalidosRetornam422() {
        Sessao sessao = cadastrarComAssinaturaAtiva();
        chamar(HttpMethod.GET, "/api/clientes?status=unknown", sessao.token(), null, 422);
        chamar(HttpMethod.GET, "/api/receitas?status=unknown", sessao.token(), null, 422);
        chamar(HttpMethod.GET, "/api/despesas/not-an-id", sessao.token(), null, 422);
        chamar(HttpMethod.GET, "/api/receitas?projeto_id=invalid", sessao.token(), null, 422);
        chamar(HttpMethod.PATCH, "/api/clientes/1/status", sessao.token(), Map.of(), 422);
        chamar(HttpMethod.POST, "/api/projetos", sessao.token(),
            Map.of("client_id", 1, "name", "Projeto", "expected_cost", "-1.00"), 422);
    }

    @Test
    void expiracaoJwtEErrosHttpPreservamStatus() {
        Sessao sessao = cadastrarComAssinaturaAtiva();
        Long empresaId = bancoDados.queryForObject("select empresa_id from usuarios where id = ?", Long.class, sessao.usuarioId());
        JwtClaimsSet expirado = JwtClaimsSet.builder().subject(sessao.email())
            .issuedAt(Instant.now().minusSeconds(120)).expiresAt(Instant.now().minusSeconds(30))
            .claim("user_id", sessao.usuarioId()).claim("company_id", empresaId).build();
        String token = codificadorJwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), expirado)).getTokenValue();
        chamar(HttpMethod.GET, "/api/autenticacao/usuario-atual", token, null, 401);
        chamar(HttpMethod.GET, "/api/missing-route", null, null, 401);
        chamar(HttpMethod.GET, "/api/missing-route", sessao.token(), null, 403);
        chamar(HttpMethod.POST, "/api/autenticacao/usuario-atual", sessao.token(), Map.of(), 405);
        HttpHeaders cabecalhos = new HttpHeaders();
        cabecalhos.setContentType(MediaType.TEXT_PLAIN);
        cabecalhos.setBearerAuth(sessao.token());
        ResponseEntity<JsonNode> resposta = http.exchange("/api/clientes", HttpMethod.POST,
            new HttpEntity<>("invalid content type", cabecalhos), JsonNode.class);
        assertThat(resposta.getStatusCode().value()).isEqualTo(415);
    }

    @Test
    void receitaPropagaOrcamentoPreservaEdicaoEBloqueiaExclusao() {
        Sessao sessao = cadastrarComAssinaturaAtiva();
        long projetoId = criarProjeto(sessao, criarCliente(sessao).get("id").asLong()).get("id").asLong();
        long categoriaId = criarCategoria(sessao, "revenue").get("id").asLong();
        long orcamentoId = inserirOrcamento(empresaId(sessao));
        var cadastro = new java.util.HashMap<String, Object>(Map.of(
            "project_id", projetoId, "category_id", categoriaId, "total_amount", "100.00",
            "due_date", "2028-01-31", "installment_count", 3, "description", "Receita vinculada",
            "orcamento_id", orcamentoId));
        JsonNode parcelas = chamar(HttpMethod.POST, "/api/receitas", sessao.token(), cadastro, 201);
        for (JsonNode parcela : parcelas) {
            assertThat(parcela.get("orcamento_id").asLong()).isEqualTo(orcamentoId);
        }
        chamar(HttpMethod.DELETE, "/api/orcamentos/" + orcamentoId, sessao.token(), null, 409);
        var edicao = new java.util.HashMap<String, Object>(Map.of(
            "project_id", projetoId, "category_id", categoriaId, "amount", "33.34",
            "due_date", "2028-02-01", "status", "pending", "description", "Editada"));
        String caminho = "/api/receitas/" + parcelas.get(0).get("id").asLong();
        assertThat(chamar(HttpMethod.PUT, caminho, sessao.token(), edicao, 200).get("orcamento_id").asLong())
            .isEqualTo(orcamentoId);
        long externo = inserirOrcamento(empresaId(cadastrar()));
        for (Long tentativa : new Long[]{orcamentoId, externo, null}) {
            edicao.put("orcamento_id", tentativa);
            chamar(HttpMethod.PUT, caminho, sessao.token(), edicao, 422);
        }
        cadastro.put("orcamento_id", externo);
        chamar(HttpMethod.POST, "/api/receitas", sessao.token(), cadastro, 422);
        cadastro.put("orcamento_id", Long.MAX_VALUE);
        chamar(HttpMethod.POST, "/api/receitas", sessao.token(), cadastro, 422);
        chamar(HttpMethod.DELETE, "/api/receitas/grupos/" + parcelas.get(0).get("grupo_parcelamento_id").asText(),
            sessao.token(), null, 204);
        chamar(HttpMethod.DELETE, "/api/orcamentos/" + orcamentoId, sessao.token(), null, 204);
    }

    @Test
    void orcamentosPersistemDatasCivisEVinculoOpcionalSemCascade() {
        Sessao sessao = cadastrarComAssinaturaAtiva();
        long receitaId = criarReceitaSemOrcamento(sessao);
        long empresaId = empresaId(sessao);
        TransactionTemplate transacao = new TransactionTemplate(transacoes);
        Long orcamentoId = transacao.execute(status -> {
            Receita receita = entidades.find(Receita.class, receitaId);
            assertThat(receita.getOrcamento()).isNull();
            Orcamento orcamento = new Orcamento();
            orcamento.setEmpresa(entidades.getReference(Empresa.class, empresaId));
            orcamento.setCliente(receita.getProjeto().getCliente());
            orcamento.setValorFinal(new BigDecimal("9999999999.99"));
            orcamento.setDescricao("Proposta persistida");
            orcamento.setValorSugerido(new BigDecimal("9999999999.99"));
            orcamento.setDataEmissao(LocalDate.of(2028, 2, 29));
            entidades.persist(orcamento);
            receita.setOrcamento(orcamento);
            entidades.flush();
            entidades.clear();
            Orcamento carregado = entidades.find(Receita.class, receitaId).getOrcamento();
            assertThat(carregado.getEmpresa().getId()).isEqualTo(empresaId);
            assertThat(carregado.getDataEmissao()).isEqualTo(LocalDate.of(2028, 2, 29));
            
            assertThat(carregado.getValorSugerido()).isEqualByComparingTo("9999999999.99");
            return carregado.getId();
        });
        assertThatThrownBy(() -> bancoDados.update("delete from orcamentos where id = ?", orcamentoId))
            .isInstanceOf(DataIntegrityViolationException.class);
        transacao.executeWithoutResult(status -> entidades.remove(entidades.find(Receita.class, receitaId)));
        assertThat(bancoDados.queryForObject("select count(*) from orcamentos where id = ?", Long.class, orcamentoId))
            .isEqualTo(1L);
    }

    @Test
    void fkCompostaRecusaOutraEmpresaEPreservaReceitaSemVinculo() {
        Sessao sessao = cadastrarComAssinaturaAtiva();
        long receitaId = criarReceitaSemOrcamento(sessao);
        long orcamentoExterno = inserirOrcamento(empresaId(cadastrar()));
        assertThatThrownBy(() -> bancoDados.update("update receitas set orcamento_id = ? where id = ?",
            orcamentoExterno, receitaId)).isInstanceOf(DataIntegrityViolationException.class);
        assertThat(bancoDados.queryForObject("select orcamento_id from receitas where id = ?", Long.class, receitaId))
            .isNull();
        bancoDados.update("delete from orcamentos where id = ?", orcamentoExterno);
    }

    @Test
    void esquemaRecusaValoresStatusDescricaoEDatasInvalidos() {
        long empresaId = empresaId(cadastrar());
        for (String valor : new String[] {"0", "-0.01", "10000000000.00"}) {
            assertThatThrownBy(() -> bancoDados.update("""
                insert into orcamentos (empresa_id, cliente_id, descricao, valor_sugerido, valor_final, status, data_emissao)
                values (?, ?, 'Proposta', ?, 10, 'pendente', date '2028-02-29')
                """, empresaId, clienteSql(empresaId), new BigDecimal(valor))).isInstanceOf(DataIntegrityViolationException.class);
        }
        long id = inserirOrcamento(empresaId);
        for (String alteracao : new String[] {"status = 'inexistente'", "status = null", "descricao = ' '",
                "descricao = null", "data_emissao = null"}) {
            assertThatThrownBy(() -> bancoDados.update("update orcamentos set " + alteracao + " where id = ?", id))
                .isInstanceOf(DataIntegrityViolationException.class);
        }
        bancoDados.update("update orcamentos set valor_sugerido = 0.01 where id = ?", id);
        bancoDados.update("delete from orcamentos where id = ?", id);
    }

    @Test
    void exclusaoEVinculoConcorrentesNaoProduzemReceitaOrfa() throws Exception {
        Sessao sessao = cadastrarComAssinaturaAtiva();
        long receitaId = criarReceitaSemOrcamento(sessao);
        for (boolean vinculoPrimeiro : new boolean[] {true, false}) {
            long orcamentoId = inserirOrcamento(empresaId(sessao));
            try (Connection primeira = bancoDados.getDataSource().getConnection();
                 Connection segunda = bancoDados.getDataSource().getConnection()) {
                primeira.setAutoCommit(false);
                segunda.setAutoCommit(false);
                try {
                    try (var limite = segunda.createStatement()) {
                        limite.execute("set local lock_timeout = '250ms'");
                    }
                    String vincular = "update receitas set orcamento_id = " + orcamentoId + " where id = " + receitaId;
                    String excluir = "delete from orcamentos where id = " + orcamentoId;
                    try (var operacao = primeira.createStatement(); var concorrente = segunda.createStatement()) {
                        operacao.executeUpdate(vinculoPrimeiro ? vincular : excluir);
                        assertThatThrownBy(() -> concorrente.executeUpdate(vinculoPrimeiro ? excluir : vincular))
                            .isInstanceOfSatisfying(SQLException.class, erro -> assertThat(erro.getSQLState()).isEqualTo("55P03"));
                        segunda.rollback();
                        primeira.commit();
                        assertThatThrownBy(() -> concorrente.executeUpdate(vinculoPrimeiro ? excluir : vincular))
                            .isInstanceOfSatisfying(SQLException.class, erro -> assertThat(erro.getSQLState()).isEqualTo("23503"));
                    }
                } finally {
                    primeira.rollback();
                    segunda.rollback();
                }
            }
            if (vinculoPrimeiro) {
                bancoDados.update("update receitas set orcamento_id = null where id = ?", receitaId);
                bancoDados.update("delete from orcamentos where id = ?", orcamentoId);
            }
        }
        assertThat(bancoDados.queryForObject("select orcamento_id from receitas where id = ?", Long.class, receitaId))
            .isNull();
    }

    private long empresaId(Sessao sessao) {
        return bancoDados.queryForObject("select empresa_id from usuarios where id = ?", Long.class, sessao.usuarioId());
    }

    @Test
    void conversaoCopiaSnapshotAtomicamenteEImpedeDuplicata() {
        var sessao = cadastrarComAssinaturaAtiva();
        long cliente = criarCliente(sessao).get("id").asLong();
        long servico = chamar(HttpMethod.POST,"/api/servicos",sessao.token(),
                Map.of("nome","Servico da conversao","preco_base","10.00"),201).get("id").asLong();
        var proposta = chamar(HttpMethod.POST,"/api/orcamentos",sessao.token(),Map.of(
                "cliente_id",cliente,"descricao","Proposta aprovada","data_emissao","2028-02-29",
                "status","aprovado","valor_final","8.00","servicos",java.util.List.of(Map.of(
                        "servico_id",servico,"descricao","Snapshot original","quantidade","2.000","valor_unitario","5.00"))),201);
        long id = proposta.get("id").asLong();
        assertThat(proposta.get("valor_sugerido").asText()).isEqualTo("10.00");
        assertThat(proposta.get("valor_final").asText()).isEqualTo("8.00");
        Long receitasAntes = bancoDados.queryForObject("select count(*) from receitas",Long.class);
        bancoDados.execute("""
                create function rejeitar_snapshot_fase1() returns trigger language plpgsql as $$
                begin raise exception 'Falha sintetica snapshot'; end $$
                """);
        bancoDados.execute("create trigger rejeitar_snapshot_fase1 before insert on projeto_servicos for each row execute function rejeitar_snapshot_fase1()");
        try {
            var falha = executarRequisicao(HttpMethod.POST,"/api/orcamentos/"+id+"/projeto",sessao.token(),Map.of("nome","Projeto revertido"));
            assertThat(falha.getStatusCode().isError()).isTrue();
            assertThat(bancoDados.queryForObject("select count(*) from projetos where orcamento_id = ?",Long.class,id)).isZero();
        } finally {
            bancoDados.execute("drop trigger rejeitar_snapshot_fase1 on projeto_servicos");
            bancoDados.execute("drop function rejeitar_snapshot_fase1()");
        }
        var projeto = chamar(HttpMethod.POST,"/api/orcamentos/"+id+"/projeto",sessao.token(),Map.of("nome","Projeto convertido"),201);
        assertThat(projeto.get("status").asText()).isEqualTo("ativo");
        assertThat(projeto.get("orcamento_id").asLong()).isEqualTo(id);
        assertThat(projeto.get("cliente_id").asLong()).isEqualTo(cliente);
        assertThat(bancoDados.queryForObject("select descricao from projeto_servicos where projeto_id = ?",String.class,projeto.get("id").asLong())).isEqualTo("Snapshot original");
        assertThat(bancoDados.queryForObject("select count(*) from receitas",Long.class)).isEqualTo(receitasAntes);
        chamar(HttpMethod.POST,"/api/orcamentos/"+id+"/projeto",sessao.token(),Map.of("nome","Duplicado"),409);
        chamar(HttpMethod.PATCH,"/api/orcamentos/"+id+"/status",sessao.token(),Map.of("status","aprovado"),409);
        chamar(HttpMethod.DELETE,"/api/orcamentos/"+id,sessao.token(),null,409);
        chamar(HttpMethod.DELETE,"/api/projetos/"+projeto.get("id").asLong(),sessao.token(),null,409);
        assertThat(chamar(HttpMethod.GET,"/api/orcamentos/"+id,sessao.token(),null,200).get("projeto_id").asLong()).isEqualTo(projeto.get("id").asLong());
    }

    private long clienteSql(long empresaId) {
        return bancoDados.queryForObject("insert into clientes (empresa_id,nome) values (?, 'Cliente SQL') returning id", Long.class, empresaId);
    }

    private long inserirOrcamento(long empresaId) {
        return bancoDados.queryForObject("""
            insert into orcamentos (empresa_id, cliente_id, descricao, valor_sugerido, valor_final, status, data_emissao)
            values (?, ?, 'Proposta SQL', 10.00, 10.00, 'pendente', date '2028-02-29') returning id
            """, Long.class, empresaId, clienteSql(empresaId));
    }

    private long criarReceitaSemOrcamento(Sessao sessao) {
        long projetoId = criarProjeto(sessao, criarCliente(sessao).get("id").asLong()).get("id").asLong();
        long categoriaId = criarCategoria(sessao, "revenue").get("id").asLong();
        return chamar(HttpMethod.POST, "/api/receitas", sessao.token(), Map.of(
            "project_id", projetoId, "category_id", categoriaId, "total_amount", "10.00",
            "due_date", "2028-02-29", "description", "Receita anterior ao vinculo"), 201).get(0).get("id").asLong();
    }

    @Test
    void cadastroPendenteESuspensaoBloqueiamMesmoJwtSemBloquearContexto() {
        Sessao sessao = cadastrar();
        assertThat(chamar(HttpMethod.GET, "/api/clientes", sessao.token(), null, 403).get("codigo").asText())
            .isEqualTo("ASSINATURA_BLOQUEADA");
        chamar(HttpMethod.GET, "/api/auth/me", sessao.token(), null, 200);
        ativarAssinatura(sessao);
        chamar(HttpMethod.GET, "/api/clientes", sessao.token(), null, 200);
        bancoDados.update("update assinaturas set status = 'suspensa' where empresa_id = ?", empresaId(sessao));
        assertThat(chamar(HttpMethod.GET, "/api/clientes", sessao.token(), null, 403).get("codigo").asText())
            .isEqualTo("ASSINATURA_BLOQUEADA");
        chamar(HttpMethod.GET, "/api/auth/me", sessao.token(), null, 200);
    }

    private Sessao cadastrarComAssinaturaAtiva() {
        Sessao sessao = cadastrar();
        ativarAssinatura(sessao);
        return sessao;
    }

    private void ativarAssinatura(Sessao sessao) {
        assertThat(bancoDados.update("""
            update assinaturas set status = 'ativa', inicia_em = current_timestamp,
                expira_em = current_timestamp + interval '1 day' where empresa_id = ?
            """, empresaId(sessao))).isEqualTo(1);
    }

    private Sessao cadastrar() {
        String chave = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        String email = chave + "@example.com";
        JsonNode cadastro = chamar(HttpMethod.POST, "/api/autenticacao/cadastrar-empresa", null,
            Map.of("company_name", "Agencia " + chave, "user_name", "Usuario Teste", "username", chave,
                "email", email, "password", "test-password"), 201);
        JsonNode autenticacao = chamar(HttpMethod.POST, "/api/autenticacao/entrar", null,
            Map.of("identifier", chave.toUpperCase(), "password", "test-password"), 200);
        return new Sessao(autenticacao.get("token_acesso").asText(), email, cadastro.get("usuario_id").asLong());
    }

    private Map<String, Object> dadosCliente(String nome) {
        return Map.of("name", nome, "company_name", "Empresa Teste", "document", "529.982.247-25",
            "email", "cliente@example.com", "phone", "(11) 99999-9999");
    }

    private JsonNode criarCliente(Sessao sessao) {
        return chamar(HttpMethod.POST, "/api/clientes", sessao.token(), dadosCliente("Cliente Teste"), 201);
    }

    private JsonNode criarProjeto(Sessao sessao, long clienteId) {
        return chamar(HttpMethod.POST, "/api/projetos", sessao.token(), Map.of("client_id", clienteId, "name", "Projeto Teste"), 201);
    }

    private JsonNode criarCategoria(Sessao sessao, String tipo) {
        return chamar(HttpMethod.POST, "/api/categorias", sessao.token(), Map.of("name", "Categoria " + tipo, "type", tipo), 201);
    }

    private JsonNode chamar(HttpMethod metodo, String caminho, String token, Object corpo, int status) {
        ResponseEntity<JsonNode> resposta = executarRequisicao(metodo, caminho, token, corpo);
        assertThat(resposta.getStatusCode().value()).as("%s %s returned %s", metodo, caminho, resposta.getBody()).isEqualTo(status);
        return resposta.getBody();
    }

    private ResponseEntity<JsonNode> executarRequisicao(HttpMethod metodo, String caminho, String token, Object corpo) {
        HttpHeaders cabecalhos = new HttpHeaders();
        cabecalhos.setContentType(MediaType.APPLICATION_JSON);
        if (token != null) cabecalhos.setBearerAuth(token);
        return http.exchange(caminho, metodo, new HttpEntity<>(corpo, cabecalhos), JsonNode.class);
    }

    private record Sessao(String token, String email, long usuarioId) {}

    private String gerarCnpjTeste(long sequencia) {
        String valorBase = String.format("%012d", sequencia);
        for (int verificador = 0; verificador < 100; verificador++) {
            String candidato = valorBase + String.format("%02d", verificador);
            if (com.agencia.financeiro.compartilhado.validacao.ValidacaoCadastro.isCnpjValido(candidato)) return candidato;
        }
        throw new IllegalStateException("Nao foi possivel gerar um CNPJ sintetico exclusivo.");
    }
}

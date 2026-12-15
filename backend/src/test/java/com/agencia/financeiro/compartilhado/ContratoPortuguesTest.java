package com.agencia.financeiro.compartilhado;

import com.agencia.financeiro.cliente.dto.ClienteRequest;
import com.agencia.financeiro.cliente.dto.ClienteResponse;
import com.agencia.financeiro.projeto.enums.StatusProjeto;
import com.agencia.financeiro.receita.enums.StatusReceita;
import com.agencia.financeiro.despesa.enums.StatusDespesa;
import com.agencia.financeiro.usuario.enums.PerfilUsuario;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class ContratoPortuguesTest {
    private final ObjectMapper json = new ObjectMapper().findAndRegisterModules();

    @Test void respostasEEntradasUsamPortuguesComAliasLegado() throws Exception {
        var resposta = new ClienteResponse(1L, 2L, "Cliente", "Empresa", "123", "a@b.com", "11999999999", null, null, true, null, null);
        var arvore = json.valueToTree(resposta);
        assertThat(arvore.has("empresa_id")).isTrue();
        assertThat(arvore.has("nome")).isTrue();
        assertThat(arvore.has("ativo")).isTrue();
        assertThat(arvore.has("criado_em")).isTrue();
        assertThat(arvore.has("company_id")).isFalse();
        assertThat(arvore.has("name")).isFalse();
        assertThat(json.readValue("{\"nome\":\"Cliente\",\"ativo\":false}", ClienteRequest.class).getNome()).isEqualTo("Cliente");
        assertThat(json.readValue("{\"name\":\"Cliente\",\"is_active\":false}", ClienteRequest.class).getAtivo()).isFalse();
    }

    @Test void enumsExternosPortuguesesPreservamPersistenciaELegado() throws Exception {
        assertThat(json.writeValueAsString(StatusProjeto.PLANEJADO)).isEqualTo("\"planejado\"");
        assertThat(json.writeValueAsString(StatusReceita.RECEBIDA)).isEqualTo("\"recebido\"");
        assertThat(json.writeValueAsString(StatusDespesa.PAGA)).isEqualTo("\"pago\"");
        assertThat(json.writeValueAsString(PerfilUsuario.PROPRIETARIO)).isEqualTo("\"proprietario\"");
        assertThat(StatusProjeto.deValorExterno("planned")).isEqualTo(StatusProjeto.PLANEJADO);
        assertThat(StatusProjeto.deValorExterno("planejado")).isEqualTo(StatusProjeto.PLANEJADO);
        assertThat(new StatusReceita.Conversor().convertToDatabaseColumn(StatusReceita.RECEBIDA)).isEqualTo("recebida");
    }

    @Test void autenticacaoPortuguesaEAliasesLegadosFuncionam() throws Exception {
        var atual = new com.agencia.financeiro.autenticacao.dto.UsuarioAtualResponse(1L,"Nome","usuario","a@b.com",true,"proprietario",
            new com.agencia.financeiro.autenticacao.dto.UsuarioAtualResponse.ContextoEmpresa(2L,"Empresa","ativo"),
            new com.agencia.financeiro.autenticacao.dto.UsuarioAtualResponse.ContextoAssinatura(3L,"pendente",4L,"inicial","Inicial",null,false));
        var arvore = json.valueToTree(new com.agencia.financeiro.autenticacao.dto.AutenticacaoResponse("token","bearer",atual));
        assertThat(arvore.path("usuario").path("empresa").path("nome").asText()).isEqualTo("Empresa");
        assertThat(arvore.path("usuario").path("assinatura").has("acesso_ativo")).isTrue();
        assertThat(arvore.has("token_acesso")).isTrue();
        var entrada = json.readValue("{\"identificador\":\"USUARIO\",\"senha\":\"segredo\"}", com.agencia.financeiro.autenticacao.dto.AutenticacaoRequest.class);
        assertThat(entrada.identificador()).isEqualTo("usuario");
        assertThat(entrada.senha()).isEqualTo("segredo");
        var legado = json.readValue("{\"identifier\":\"USUARIO\",\"password\":\"segredo\"}", com.agencia.financeiro.autenticacao.dto.AutenticacaoRequest.class);
        assertThat(legado).isEqualTo(entrada);
    }

    @Test void errosMantemEnvelopePadraoECompatibilidadeComFrontend() {
        var request = new org.springframework.mock.web.MockHttpServletRequest();
        request.setRequestURI("/api/teste");
        var resposta = new com.agencia.financeiro.compartilhado.exception.TratadorExcecoesApi()
            .tratarEntradaInvalida(new IllegalArgumentException(), request);
        assertThat(resposta.getBody())
            .containsKeys("timestamp", "status", "error", "message", "path", "detalhe")
            .doesNotContainKeys("codigo", "detail");
        assertThat(resposta.getBody().get("detalhe")).isEqualTo(resposta.getBody().get("message"));
        assertThat(resposta.getBody().get("path")).isEqualTo("/api/teste");
        assertThat(new com.agencia.financeiro.saude.service.SaudeService().obterInicio()).containsKey("mensagem");
    }

    @Test void paginacaoUsaPageESizeNoJsonENosParametros() throws Exception {
        var resposta = json.valueToTree(new com.agencia.financeiro.compartilhado.dto.PaginaResponse<>(java.util.List.of(), 2, 10, 0, 0, null));
        assertThat(resposta.path("page").asInt()).isEqualTo(2);
        assertThat(resposta.path("size").asInt()).isEqualTo(10);
        assertThat(resposta.has("pagina")).isFalse();
        assertThat(resposta.has("tamanho")).isFalse();
        for (String modulo : new String[]{"cliente", "projeto", "categoria", "receita", "despesa", "orcamento"}) {
            String nome = Character.toUpperCase(modulo.charAt(0)) + modulo.substring(1);
            var controlador = Class.forName("com.agencia.financeiro." + modulo + ".controller." + nome + "Controller");
            var parametros = java.util.Arrays.stream(controlador.getDeclaredMethods())
                .filter(m -> m.isAnnotationPresent(org.springframework.web.bind.annotation.GetMapping.class))
                .flatMap(m -> java.util.Arrays.stream(m.getParameters()))
                .map(p -> p.getAnnotation(org.springframework.web.bind.annotation.RequestParam.class))
                .filter(java.util.Objects::nonNull).map(p -> p.name()).toList();
            assertThat(parametros).contains("page", "size");
        }
    }

    @Test void listagensPossuemContratoPaginadoNoBanco() throws Exception {
        for (String modulo : new String[]{"cliente", "projeto", "categoria", "receita", "despesa", "orcamento"}) {
            String nome = Character.toUpperCase(modulo.charAt(0)) + modulo.substring(1);
            var repositorio = Class.forName("com.agencia.financeiro." + modulo + ".dao." + nome + "Repository");
            assertThat(java.util.Arrays.stream(repositorio.getDeclaredMethods()).anyMatch(m ->
                java.util.Arrays.asList(m.getParameterTypes()).contains(org.springframework.data.domain.Pageable.class)
                && org.springframework.data.domain.Page.class.isAssignableFrom(m.getReturnType())))
                .as("Paginacao SQL de %s", modulo).isTrue();
        }
    }
}

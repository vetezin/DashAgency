package com.agencia.financeiro.orcamento;

import com.agencia.financeiro.orcamento.dto.OrcamentoRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.InvalidNullException;
import com.fasterxml.jackson.databind.json.JsonMapper;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.*;

class OrcamentoRequestTest {
    private static final ValidatorFactory FABRICA = Validation.buildDefaultValidatorFactory();
    private final ObjectMapper mapper = JsonMapper.builder().findAndAddModules().build();

    @AfterAll static void fechar() { FABRICA.close(); }

    private OrcamentoRequest ler(String campos) throws Exception {
        return mapper.readValue("{\"cliente_id\":3,\"descricao\":\"  Proposta  \"," + campos + "}", OrcamentoRequest.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "0.001", "10000000000", "1.001"})
    void rejeitaValorForaDoContrato(String valor) throws Exception {
        var request = ler("\"valor_final\":" + valor + ",\"data_emissao\":\"2026-11-11\"");
        assertThat(FABRICA.getValidator().validate(request)).isNotEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.01", "9999999999.99"})
    void aceitaLimitesENormalizaDescricao(String valor) throws Exception {
        var request = ler("\"valor_final\":" + valor + ",\"data_emissao\":\"2026-11-11\"");
        assertThat(FABRICA.getValidator().validate(request)).isEmpty();
        assertThat(request.getDescricao()).isEqualTo("Proposta");
    }

    @Test void rejeitaStatusNullExplicito() {
        assertThatThrownBy(() -> ler("\"valor_final\":1,\"status\":null"))
                .isInstanceOf(InvalidNullException.class);
    }

    @Test void exigeEmissao() throws Exception {
        assertThat(FABRICA.getValidator().validate(ler("\"valor_final\":1,\"data_emissao\":null"))).isNotEmpty();
    }

    @Test void exigeCliente() throws Exception {
        var request = ler("\"valor_final\":1,\"data_emissao\":\"2026-11-11\"");
        request.setClienteId(null);
        assertThat(FABRICA.getValidator().validate(request)).isNotEmpty();
    }

    @Test void exigeEmissaoMasTotalPodeSerCalculadoPeloServico() throws Exception {
        assertThat(FABRICA.getValidator().validate(ler("\"valor_final\":1"))).isNotEmpty();
        // Obrigatoriedade de composicao no POST e total legado dependem do estado no service.
        assertThat(FABRICA.getValidator().validate(ler("\"data_emissao\":\"2026-11-11\""))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "a", "   "})
    void rejeitaDescricaoCurta(String descricao) throws Exception {
        var request = ler("\"valor_final\":1,\"data_emissao\":\"2026-11-11\"");
        request.setDescricao(descricao);
        assertThat(FABRICA.getValidator().validate(request)).isNotEmpty();
    }

    @Test void limitaDescricaoA200() throws Exception {
        var request = ler("\"valor_final\":1,\"data_emissao\":\"2026-11-11\"");
        request.setDescricao("a".repeat(200));
        assertThat(FABRICA.getValidator().validate(request)).isEmpty();
        request.setDescricao("a".repeat(201));
        assertThat(FABRICA.getValidator().validate(request)).isNotEmpty();
    }

    @Test void respostaUsaDecimalTextualEDatasCivisDaConfiguracaoAtual() throws Exception {
        try (var contexto = new org.springframework.context.annotation.AnnotationConfigApplicationContext(
                com.agencia.financeiro.configuracao.ConfiguracaoJson.class)) {
            var builder = new org.springframework.http.converter.json.Jackson2ObjectMapperBuilder();
            contexto.getBeansOfType(org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer.class)
                    .values().forEach(customizer -> customizer.customize(builder));
            ObjectMapper configurado = builder.featuresToDisable(
                    com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS).build();
            var entidade = new com.agencia.financeiro.orcamento.model.Orcamento();
            var empresa = new com.agencia.financeiro.empresa.model.Empresa();
            empresa.setId(7L);
            entidade.setEmpresa(empresa);
            var cliente = new com.agencia.financeiro.cliente.model.Cliente(); cliente.setId(3L); entidade.setCliente(cliente);
            entidade.setValorFinal(new java.math.BigDecimal("9999999999.99"));
            entidade.setDataEmissao(java.time.LocalDate.of(2026, 11, 11));
            var json = configurado.readTree(configurado.writeValueAsString(
                    com.agencia.financeiro.orcamento.dto.OrcamentoResponse.deEntidade(entidade)));
            assertThat(json.get("valor_final").isTextual()).isTrue();
            assertThat(json.get("valor_final").asText()).isEqualTo("9999999999.99");
            assertThat(json.get("data_emissao").asText()).isEqualTo("2026-11-11");
            assertThat(json.has("data_validade")).isFalse();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"servico_id\":null,\"descricao\":\"Contrato\",\"quantidade\":1,\"valor_unitario\":1}",
            "{\"servico_id\":1,\"descricao\":\"a\",\"quantidade\":1,\"valor_unitario\":1}",
            "{\"servico_id\":1,\"descricao\":\"Contrato\",\"quantidade\":0,\"valor_unitario\":1}",
            "{\"servico_id\":1,\"descricao\":\"Contrato\",\"quantidade\":1.0001,\"valor_unitario\":1}",
            "{\"servico_id\":1,\"descricao\":\"Contrato\",\"quantidade\":1000000000,\"valor_unitario\":1}",
            "{\"servico_id\":1,\"descricao\":\"Contrato\",\"quantidade\":1,\"valor_unitario\":1.001}",
            "{\"servico_id\":1,\"descricao\":\"Contrato\",\"quantidade\":1,\"valor_unitario\":-1}",
            "{\"servico_id\":1,\"descricao\":\"Contrato\",\"quantidade\":1,\"valor_unitario\":10000000000}", "null"})
    void validaCadaLinhaDaComposicao(String item) throws Exception {
        var request = ler("\"data_emissao\":\"2026-11-12\",\"servicos\":[" + item + "]");
        assertThat(FABRICA.getValidator().validate(request)).isNotEmpty();
    }

    @Test void permiteTotalAusenteComComposicaoValida() throws Exception {
        var request = ler("\"data_emissao\":\"2026-11-12\",\"servicos\":[{\"servico_id\":1,\"descricao\":\" Contrato \",\"quantidade\":999999999.999,\"valor_unitario\":0}]");
        assertThat(FABRICA.getValidator().validate(request)).isEmpty();
        assertThat(request.getServicos().getFirst().getDescricao()).isEqualTo("Contrato");
    }

    @Test void aceitaValidadeIgual() throws Exception {
        var request = ler("\"valor_final\":1,\"data_emissao\":\"2026-11-11\"");
        assertThat(FABRICA.getValidator().validate(request)).isEmpty();
    }
}

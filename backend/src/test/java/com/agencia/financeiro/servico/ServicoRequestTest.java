package com.agencia.financeiro.servico;

import com.agencia.financeiro.servico.dto.ServicoRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.*;

class ServicoRequestTest {
    private static final ValidatorFactory FACTORY = Validation.buildDefaultValidatorFactory();
    private static final Validator VALIDATOR = FACTORY.getValidator();
    private final ObjectMapper mapper = new ObjectMapper();

    @AfterAll static void fechar() { FACTORY.close(); }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "a"})
    void rejeitaNomeInvalido(String nome) {
        assertThat(VALIDATOR.validate(request(nome, "0"))).extracting(v -> v.getPropertyPath().toString()).contains("nome");
    }

    @Test void validaLimitesNomeNormalizado() {
        assertThat(VALIDATOR.validate(request(" ab ", "0"))).isEmpty();
        assertThat(request(" ab ", "0").getNome()).isEqualTo("ab");
        assertThat(VALIDATOR.validate(request("a".repeat(150), "0"))).isEmpty();
        assertThat(VALIDATOR.validate(request("a".repeat(151), "0"))).isNotEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"-0.01", "10000000000.00", "1.001"})
    void rejeitaPrecoForaPrecisao(String preco) {
        assertThat(VALIDATOR.validate(request("Servico", preco))).extracting(v -> v.getPropertyPath().toString()).contains("precoBase");
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "0.01", "9999999999.99"})
    void aceitaLimitesPreco(String preco) { assertThat(VALIDATOR.validate(request("Servico", preco))).isEmpty(); }

    @Test void exigePreco() {
        assertThat(VALIDATOR.validate(new ServicoRequest("Servico", null, null, true))).isNotEmpty();
    }

    @Test void normalizaDescricaoSemLimiteArbitrario() {
        assertThat(new ServicoRequest("Servico", "  ", BigDecimal.ZERO, true).getDescricao()).isNull();
        assertThat(new ServicoRequest("Servico", " texto ", BigDecimal.ZERO, true).getDescricao()).isEqualTo("texto");
        assertThat(VALIDATOR.validate(new ServicoRequest("Servico", "a".repeat(20000), BigDecimal.ZERO, true))).isEmpty();
    }

    @Test void jsonPortuguesAtivoPadraoENuloRejeitado() throws Exception {
        ServicoRequest dto = mapper.readValue("{\"nome\":\"Servico\",\"preco_base\":0}", ServicoRequest.class);
        assertThat(dto.getAtivo()).isTrue();
        assertThat(dto.getPrecoBase()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(mapper.writeValueAsString(dto)).contains("\"preco_base\"").doesNotContain("empresa_id");
        assertThatThrownBy(() -> mapper.readValue("{\"ativo\":null}", ServicoRequest.class)).isInstanceOf(com.fasterxml.jackson.databind.JsonMappingException.class);
    }

    private ServicoRequest request(String nome, String preco) {
        return new ServicoRequest(nome, null, new BigDecimal(preco), true);
    }
}

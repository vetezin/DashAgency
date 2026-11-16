package com.agencia.financeiro.compartilhado.validacao;

import com.agencia.financeiro.categoria.dto.CategoriaRequest;
import com.agencia.financeiro.cliente.dto.ClienteRequest;
import com.agencia.financeiro.projeto.dto.ProjetoRequest;
import com.agencia.financeiro.categoria.enums.TipoCategoria;
import com.agencia.financeiro.projeto.enums.StatusProjeto;
import com.agencia.financeiro.compartilhado.exception.ExcecaoApi;
import com.agencia.financeiro.compartilhado.validacao.ValidacaoCadastro;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.InvalidNullException;
import com.fasterxml.jackson.databind.json.JsonMapper;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RequisicoesCadastroTest {
    private static final ValidatorFactory FABRICA = Validation.buildDefaultValidatorFactory();
    private static final Validator VALIDADOR = FABRICA.getValidator();
    private final ObjectMapper mapeador = JsonMapper.builder()
            .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE).build();

    @AfterAll
    static void fecharValidador() {
        FABRICA.close();
    }

    @Test
    void normalizaCamposClienteEPreservaAtividadePadrao() throws Exception {
        ClienteRequest requisicao = mapeador.readValue("""
                {"name":"  Maria Souza  ","company_name":" Acme Ltda ",
                 "document":"529.982.247-25","email":"MARIA@EXAMPLE.COM",
                 "phone":"(11) 99999-9999","address":" Rua Um, 10 ","notes":"  "}
                """, ClienteRequest.class);

        assertThat(VALIDADOR.validate(requisicao)).isEmpty();
        assertThat(requisicao.getNome()).isEqualTo("Maria Souza");
        assertThat(requisicao.getNomeEmpresa()).isEqualTo("Acme Ltda");
        assertThat(requisicao.getDocumento()).isEqualTo("52998224725");
        assertThat(requisicao.getEmail()).isEqualTo("maria@example.com");
        assertThat(requisicao.getTelefone()).isEqualTo("11999999999");
        assertThat(requisicao.getEndereco()).isEqualTo("Rua Um, 10");
        assertThat(requisicao.getObservacoes()).isNull();
        assertThat(requisicao.getAtivo()).isTrue();
    }

    @Test
    void rejeitaDocumentosETelefonesInvalidos() {
        assertThat(ValidacaoCadastro.isCpfValido("52998224725")).isTrue();
        assertThat(ValidacaoCadastro.isCnpjValido("12345678000195")).isTrue();
        assertThat(ValidacaoCadastro.isCpfValido("11111111111")).isFalse();
        assertThat(ValidacaoCadastro.isCnpjValido("12345678000196")).isFalse();
        assertThatThrownBy(() -> ValidacaoCadastro.normalizarDocumento("111.111.111-11"))
                .isInstanceOf(ExcecaoApi.class).hasMessage("CPF ou CNPJ invalido.");
        assertThatThrownBy(() -> ValidacaoCadastro.normalizarTelefone("9999-9999"))
                .isInstanceOf(ExcecaoApi.class);
    }

    @Test
    void preservaPadroesProjetoEValidaValores() throws Exception {
        ProjetoRequest requisicao = mapeador.readValue("""
                {"client_id":1,"name":"  Campanha Institucional  ","description":"  "}
                """, ProjetoRequest.class);

        assertThat(VALIDADOR.validate(requisicao)).isEmpty();
        assertThat(requisicao.getNome()).isEqualTo("Campanha Institucional");
        assertThat(requisicao.getStatus()).isEqualTo(StatusProjeto.PLANEJADO);
        assertThat(requisicao.getReceitaPrevista()).isEqualByComparingTo("0");
        assertThat(requisicao.getDescricao()).isNull();
        ProjetoRequest invalido = new ProjetoRequest(1L, "Projeto", new BigDecimal("-1"),
                BigDecimal.ZERO, StatusProjeto.ATIVO, null);
        assertThat(VALIDADOR.validate(invalido)).isNotEmpty();
    }

    @Test
    void exigeValoresConhecidosNosEnumsProjetoECategoria() throws Exception {
        CategoriaRequest categoria = mapeador.readValue("""
                {"name":"  Software  ","type":"expense"}
                """, CategoriaRequest.class);
        assertThat(categoria.getNome()).isEqualTo("Software");
        assertThat(categoria.getTipo()).isEqualTo(TipoCategoria.DESPESA);
        assertThat(categoria.getAtivo()).isTrue();
        assertThatThrownBy(() -> mapeador.readValue("""
                {"name":"Outros","type":"other"}
                """, CategoriaRequest.class)).isInstanceOf(JsonMappingException.class);
        assertThatThrownBy(() -> mapeador.readValue("""
                {"client_id":1,"name":"Projeto","status":"unknown"}
                """, ProjetoRequest.class)).isInstanceOf(JsonMappingException.class);
    }

    @Test
    void rejeitaNuloExplicitoEmCamposComPadrao() {
        assertThatThrownBy(() -> mapeador.readValue("""
                {"name":"Software","type":"expense","is_active":null}
                """, CategoriaRequest.class)).isInstanceOf(InvalidNullException.class);
        assertThatThrownBy(() -> mapeador.readValue("""
                {"client_id":1,"name":"Projeto","expected_revenue":null}
                """, ProjetoRequest.class)).isInstanceOf(InvalidNullException.class);
    }
}

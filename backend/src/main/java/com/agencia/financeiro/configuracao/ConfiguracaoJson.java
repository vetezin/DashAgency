package com.agencia.financeiro.configuracao;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import java.io.IOException;
import java.math.BigDecimal;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfiguracaoJson {
    @Bean
    Jackson2ObjectMapperBuilderCustomizer serializacaoMonetaria() {
        return construtor -> construtor.serializerByType(BigDecimal.class, new JsonSerializer<BigDecimal>() {
            @Override
            public void serialize(BigDecimal valor, JsonGenerator gerador, SerializerProvider provedor)
                    throws IOException {
                gerador.writeString(valor.toPlainString());
            }
        });
    }
}

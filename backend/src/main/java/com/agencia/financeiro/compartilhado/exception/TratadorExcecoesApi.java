package com.agencia.financeiro.compartilhado.exception;

import jakarta.validation.ConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class TratadorExcecoesApi {
    private static final Logger log = LoggerFactory.getLogger(TratadorExcecoesApi.class);

    @ExceptionHandler(ExcecaoApi.class)
    public ResponseEntity<Map<String, Object>> tratarRegraNegocio(ExcecaoApi excecao) {
        ResponseEntity.BodyBuilder resposta = ResponseEntity.status(excecao.getStatus());
        if (excecao.getCodigo() == null) {
            return resposta.body(Map.of("detalhe", excecao.getMessage()));
        }
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("detalhe", excecao.getMessage());
        corpo.put("codigo", excecao.getCodigo());
        return resposta.body(corpo);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> tratarValidacao(MethodArgumentNotValidException excecao) {
        List<Map<String, Object>> detalhes = excecao.getBindingResult().getFieldErrors().stream()
                .map(campo -> Map.<String, Object>of(
                        "localizacao", List.of("corpo", campo.getField().replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase()),
                        "mensagem", "Valor invalido para este campo."))
                .toList();
        return ResponseEntity.unprocessableEntity().body(Map.of("detalhe", detalhes));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            HandlerMethodValidationException.class, ConstraintViolationException.class, IllegalArgumentException.class})
    public ResponseEntity<Map<String, Object>> tratarEntradaInvalida(Exception excecao) {
        Throwable causa = excecao;
        while (causa != null) {
            if (causa instanceof ExcecaoApi excecaoApi) {
                return tratarRegraNegocio(excecaoApi);
            }
            causa = causa.getCause();
        }
        return responderErro(HttpStatus.UNPROCESSABLE_ENTITY, "Dados invalidos. Confira os campos informados.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> tratarIntegridade(DataIntegrityViolationException excecao) {
        return responderErro(HttpStatus.CONFLICT, "Operacao em conflito com registros existentes ou vinculados.");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> tratarAcessoNegado(AccessDeniedException excecao) {
        return responderErro(HttpStatus.FORBIDDEN, "Voce nao possui permissao para esta operacao.");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> tratarErroInesperado(Exception excecao) {
        if (excecao instanceof ErrorResponse resposta) {
            String detalhe = resposta.getBody().getDetail();
            return ResponseEntity.status(resposta.getStatusCode()).headers(resposta.getHeaders())
                    .body(Map.of("detalhe", "Requisicao invalida."));
        }
        // Registra somente o tipo da exceção para evitar expor dados da requisição.
        log.error("Falha inesperada ao processar a requisicao. Tipo {}", excecao.getClass().getName());
        return responderErro(HttpStatus.INTERNAL_SERVER_ERROR, "Nao foi possivel concluir a operacao.");
    }

    private ResponseEntity<Map<String, Object>> responderErro(HttpStatus status, Object detalhe) {
        return ResponseEntity.status(status).body(Map.of("detalhe", detalhe));
    }
}

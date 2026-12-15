package com.agencia.financeiro.compartilhado.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.time.Instant;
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
    public ResponseEntity<Map<String, Object>> tratarExcecaoApi(ExcecaoApi excecao, HttpServletRequest request) {
        var corpo = criarCorpo(excecao.getStatus(), excecao.getMessage(), request.getRequestURI());
        if (excecao.getCodigo() != null) {
            corpo.put("codigo", excecao.getCodigo());
        }
        return ResponseEntity.status(excecao.getStatus()).body(corpo);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> tratarMethodArgumentNotValid(MethodArgumentNotValidException excecao, HttpServletRequest request) {
        var corpo = criarCorpo(HttpStatus.UNPROCESSABLE_ENTITY,
                "Dados invalidos. Confira os campos informados.", request.getRequestURI());
        corpo.put("detalhe", excecao.getBindingResult().getFieldErrors().stream()
                .map(campo -> Map.<String, Object>of(
                        "localizacao", List.of("corpo", campo.getField().replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase()),
                        "mensagem", "Valor invalido para este campo."))
                .toList());
        return ResponseEntity.unprocessableEntity().body(corpo);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            HandlerMethodValidationException.class, ConstraintViolationException.class, IllegalArgumentException.class})
    public ResponseEntity<Map<String, Object>> tratarEntradaInvalida(Exception excecao, HttpServletRequest request) {
        Throwable causa = excecao;
        while (causa != null) {
            if (causa instanceof ExcecaoApi excecaoApi) {
                return tratarExcecaoApi(excecaoApi, request);
            }
            causa = causa.getCause();
        }
        return criarResposta(HttpStatus.UNPROCESSABLE_ENTITY, "Dados invalidos. Confira os campos informados.", request.getRequestURI());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> tratarDataIntegrityViolation(DataIntegrityViolationException excecao, HttpServletRequest request) {
        return criarResposta(HttpStatus.CONFLICT, "Operacao em conflito com registros existentes ou vinculados.", request.getRequestURI());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> tratarAccessDenied(AccessDeniedException excecao, HttpServletRequest request) {
        return criarResposta(HttpStatus.FORBIDDEN, "Voce nao possui permissao para esta operacao.", request.getRequestURI());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> tratarErroInesperado(Exception excecao, HttpServletRequest request) {
        if (excecao instanceof ErrorResponse resposta) {
            HttpStatus status = HttpStatus.valueOf(resposta.getStatusCode().value());
            return ResponseEntity.status(status).headers(resposta.getHeaders())
                    .body(criarCorpo(status, "Requisicao invalida.", request.getRequestURI()));
        }
        log.error("Falha inesperada ao processar a requisicao. Tipo {}", excecao.getClass().getName());
        return criarResposta(HttpStatus.INTERNAL_SERVER_ERROR, "Nao foi possivel concluir a operacao.", request.getRequestURI());
    }

    private ResponseEntity<Map<String, Object>> criarResposta(HttpStatus status, String message, String path) {
        return ResponseEntity.status(status).body(criarCorpo(status, message, path));
    }

    private Map<String, Object> criarCorpo(HttpStatus status, String message, String path) {
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("timestamp", Instant.now().toString());
        corpo.put("status", status.value());
        corpo.put("error", status.getReasonPhrase());
        corpo.put("message", message);
        corpo.put("path", path);
        corpo.put("detalhe", message);
        return corpo;
    }
}

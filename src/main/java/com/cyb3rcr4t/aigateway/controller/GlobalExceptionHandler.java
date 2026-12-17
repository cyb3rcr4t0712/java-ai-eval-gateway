package com.cyb3rcr4t.aigateway.controller;

import com.cyb3rcr4t.aigateway.dto.ApiError;
import com.cyb3rcr4t.aigateway.guardrails.PayloadSizeFilter;
import com.cyb3rcr4t.aigateway.guardrails.PromptInjectionException;
import com.cyb3rcr4t.aigateway.observability.GatewayMetrics;
import io.github.resilience4j.ratelimiter.RequestNotPermitted;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private final GatewayMetrics metrics;

    public GlobalExceptionHandler(GatewayMetrics metrics) {
        this.metrics = metrics;
    }

    @ExceptionHandler(PromptInjectionException.class)
    public ResponseEntity<ApiError> handlePromptInjection(PromptInjectionException ex) {
        metrics.recordRequest("injection_blocked", 0L);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiError.of("PROMPT_INJECTION_BLOCKED", ex.getMessage()));
    }

    @ExceptionHandler(RequestNotPermitted.class)
    public ResponseEntity<ApiError> handleRateLimit(RequestNotPermitted ex) {
        metrics.recordRequest("rate_limited", 0L);
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .body(ApiError.of("RATE_LIMIT_EXCEEDED", "Too many requests; please retry shortly"));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex) {
        String details = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiError.of("VALIDATION_ERROR", details));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleMalformedJson(HttpMessageNotReadableException ex) {
        Throwable cause = ex;
        while (cause != null) {
            if (cause instanceof PayloadSizeFilter.PayloadTooLargeException) {
                return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                        .body(ApiError.of("PAYLOAD_TOO_LARGE", "Request body exceeds configured byte limit"));
            }
            cause = cause.getCause();
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiError.of("MALFORMED_JSON", "Request body must be valid JSON"));
    }
}

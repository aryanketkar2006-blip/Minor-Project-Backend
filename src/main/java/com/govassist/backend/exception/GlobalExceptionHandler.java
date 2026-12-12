
package com.govassist.backend.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RagServiceNotConfiguredException.class)
    public ResponseEntity<Map<String, Object>> handleRagNotConfigured(
            RagServiceNotConfiguredException ex) {
        return buildErrorResponse(
                HttpStatus.SERVICE_UNAVAILABLE,
                "RAG_SERVICE_NOT_CONFIGURED",
                ex.getMessage()
        );
    }

    @ExceptionHandler(RagServiceUnavailableException.class)
    public ResponseEntity<Map<String, Object>> handleRagUnavailable(
            RagServiceUnavailableException ex) {
        return buildErrorResponse(
                HttpStatus.SERVICE_UNAVAILABLE,
                "RAG_SERVICE_UNAVAILABLE",
                ex.getMessage()
        );
    }

    @ExceptionHandler(RagServiceBadGatewayException.class)
    public ResponseEntity<Map<String, Object>> handleRagBadGateway(
            RagServiceBadGatewayException ex) {
        return buildErrorResponse(
                HttpStatus.BAD_GATEWAY,
                "RAG_SERVICE_ERROR",
                ex.getMessage()
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationErrors(
            MethodArgumentNotValidException ex) {

        String message = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));

        return buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                "VALIDATION_ERROR",
                message
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(
            IllegalArgumentException ex) {
        return buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                "BAD_REQUEST",
                ex.getMessage()
        );
    }

    private ResponseEntity<Map<String, Object>> buildErrorResponse(
            HttpStatus status, String error, String message) {

        Map<String, Object> body = Map.of(
                "timestamp", Instant.now().toString(),
                "status", status.value(),
                "error", error,
                "message", message
        );

        return ResponseEntity.status(status).body(body);
    }
}

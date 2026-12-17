package com.govassist.backend.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Maps exceptions to a single JSON error shape:
 * {@code {"timestamp", "status", "error", "message"}}, where {@code error} is a
 * stable machine-readable code the frontend can switch on.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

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

    /** Body is missing, is not valid JSON, or has a value of the wrong type (e.g. a bad UUID). */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleUnreadableBody(
            HttpMessageNotReadableException ex) {
        return buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                "MALFORMED_REQUEST",
                "Request body is missing or is not valid JSON for this endpoint."
        );
    }

    /** E.g. a path variable that should be a UUID but is not. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex) {
        return buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                "BAD_REQUEST",
                "Invalid value for parameter '" + ex.getName() + "'."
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

    /**
     * The resource does not exist or is not the caller's. Both cases are
     * reported identically so IDs cannot be probed. The 401 status follows the
     * project specification; change {@code UNAUTHORIZED} to {@code NOT_FOUND}
     * here (one line) if the frontend prefers 404 for ownership failures.
     */
    @ExceptionHandler(ResourceAccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> handleAccessDenied(
            ResourceAccessDeniedException ex) {
        return buildErrorResponse(
                HttpStatus.UNAUTHORIZED,
                "UNAUTHORIZED_RESOURCE_ACCESS",
                ex.getMessage()
        );
    }

    @ExceptionHandler(InvalidTokenClaimsException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidTokenClaims(
            InvalidTokenClaimsException ex) {
        return buildErrorResponse(
                HttpStatus.UNAUTHORIZED,
                "INVALID_TOKEN",
                ex.getMessage()
        );
    }

    @ExceptionHandler(ResourceConflictException.class)
    public ResponseEntity<Map<String, Object>> handleConflict(
            ResourceConflictException ex) {
        return buildErrorResponse(
                HttpStatus.CONFLICT,
                "CONFLICT",
                ex.getMessage()
        );
    }

    /** A database constraint rejected the write (e.g. two identical requests raced). */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleDataIntegrity(
            DataIntegrityViolationException ex) {

        // Details stay in the server log; the client gets a generic message.
        log.warn("Data integrity violation: {}", ex.getMostSpecificCause().getClass().getSimpleName());

        return buildErrorResponse(
                HttpStatus.CONFLICT,
                "CONFLICT",
                "The request conflicts with existing data."
        );
    }

    private ResponseEntity<Map<String, Object>> buildErrorResponse(
            HttpStatus status, String error, String message) {

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", status.value());
        body.put("error", error);
        body.put("message", message == null ? "" : message);

        return ResponseEntity.status(status).body(body);
    }
}

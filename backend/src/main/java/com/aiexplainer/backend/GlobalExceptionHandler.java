package com.aiexplainer.backend;

import java.util.Comparator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // 400: a field failed validation (blank, too long, ...)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationError(
            MethodArgumentNotValidException ex) {

        String message = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .sorted(Comparator
                        .comparing(FieldError::getField,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(FieldError::getDefaultMessage,
                                Comparator.nullsLast(Comparator.naturalOrder())))
                .findFirst()
                .map(FieldError::getDefaultMessage)
                .orElse("The request is not valid.");

        return build(HttpStatus.BAD_REQUEST.value(), message);
    }

    // 400: the body is missing or is not valid JSON
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadableBody(
            HttpMessageNotReadableException ex) {

        return build(HttpStatus.BAD_REQUEST.value(), "The request body is not valid JSON.");
    }

    // 503: the AI provider could not answer. The message is already safe to show.
    @ExceptionHandler(AiProviderUnavailableException.class)
    public ResponseEntity<ErrorResponse> handleAiUnavailable(
            AiProviderUnavailableException ex) {

        return build(HttpStatus.SERVICE_UNAVAILABLE.value(), ex.getMessage());
    }

    // Everything else. Never send internal details to the browser.
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex) {

        // Spring's own web errors (404, 405, 415, ...) already know their status.
        // Without this check, this catch-all would turn them all into 500.
        if (ex instanceof org.springframework.web.ErrorResponse springError) {
            int status = springError.getStatusCode().value();
            HttpStatus resolved = HttpStatus.resolve(status);
            String message = resolved != null
                    ? resolved.getReasonPhrase()
                    : "The request could not be processed.";
            return build(status, message);
        }

        log.error("Unexpected error", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "Something went wrong on the server. Please try again.");
    }

    private ResponseEntity<ErrorResponse> build(int status, String message) {
        return ResponseEntity.status(status).body(new ErrorResponse(status, message));
    }
}
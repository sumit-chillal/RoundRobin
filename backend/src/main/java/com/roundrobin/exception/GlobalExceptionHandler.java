package com.roundrobin.exception;

import com.roundrobin.dto.ErrorResponse;
import jakarta.persistence.OptimisticLockException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final MessageSource messageSource;

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request,
            Locale locale
    ) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.put(error.getField(), error.getDefaultMessage());
        }
        String msg = msg("error.validation.failed", "One or more fields are invalid", locale);
        return build(HttpStatus.BAD_REQUEST, "Validation Failed", msg, request, fieldErrors);
    }

    @ExceptionHandler({
            IllegalArgumentException.class,
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class,
            MaxUploadSizeExceededException.class
    })
    public ResponseEntity<ErrorResponse> handleBadRequest(Exception ex, HttpServletRequest request, Locale locale) {
        String msg = ex instanceof MaxUploadSizeExceededException
                ? "Uploaded file exceeds the maximum allowed size"
                : (ex.getMessage() != null ? ex.getMessage() : msg("error.bad.request", "Invalid request", locale));
        return build(HttpStatus.BAD_REQUEST, "Bad Request", msg, request, Map.of());
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleBadCredentials(BadCredentialsException ex, HttpServletRequest request, Locale locale) {
        return build(HttpStatus.UNAUTHORIZED, "Unauthorized",
                msg("error.unauthorized", "Invalid email or password", locale), request, Map.of());
    }

    @ExceptionHandler({ForbiddenOperationException.class, AccessDeniedException.class})
    public ResponseEntity<ErrorResponse> handleForbidden(Exception ex, HttpServletRequest request, Locale locale) {
        String msg = ex.getMessage() != null ? ex.getMessage() : msg("error.forbidden", "Forbidden", locale);
        return build(HttpStatus.FORBIDDEN, "Forbidden", msg, request, Map.of());
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException ex, HttpServletRequest request, Locale locale) {
        String msg = ex.getMessage() != null ? ex.getMessage() : msg("error.not.found", "Not found", locale);
        return build(HttpStatus.NOT_FOUND, "Not Found", msg, request, Map.of());
    }

    @ExceptionHandler({
            ConflictException.class,
            DataIntegrityViolationException.class,
            ObjectOptimisticLockingFailureException.class,
            OptimisticLockException.class
    })
    public ResponseEntity<ErrorResponse> handleConflict(Exception ex, HttpServletRequest request, Locale locale) {
        String message;
        if (ex instanceof ConflictException) {
            message = ex.getMessage();
        } else if (ex instanceof ObjectOptimisticLockingFailureException || ex instanceof OptimisticLockException) {
            message = "This item was modified by another user. Please refresh and try again.";
        } else {
            message = msg("error.conflict", "Resource conflicts with existing data", locale);
        }
        return build(HttpStatus.CONFLICT, "Conflict", message, request, Map.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex, HttpServletRequest request, Locale locale) {
        log.error("Unhandled exception on {} {}", request.getMethod(), request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error",
                msg("error.internal", "An unexpected error occurred", locale), request, Map.of());
    }

    private String msg(String key, String fallback, Locale locale) {
        return messageSource.getMessage(key, null, fallback, locale == null ? Locale.ENGLISH : locale);
    }

    private ResponseEntity<ErrorResponse> build(
            HttpStatus status,
            String error,
            String message,
            HttpServletRequest request,
            Map<String, String> fieldErrors
    ) {
        ErrorResponse body = new ErrorResponse(
                Instant.now(),
                status.value(),
                error,
                message,
                request.getRequestURI(),
                fieldErrors
        );
        return ResponseEntity.status(status).body(body);
    }
}

package com.saiteja.operations.common.error;

import java.time.Instant;
import java.util.List;

import com.saiteja.operations.common.api.ApiError;
import com.saiteja.operations.common.api.FieldViolation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.validation.method.MethodValidationException;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class GlobalExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(ResourceNotFoundException exception, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, exception.getMessage(), request, List.of());
    }

    @ExceptionHandler({ResourceConflictException.class, DataIntegrityViolationException.class})
    public ResponseEntity<ApiError> handleConflict(Exception exception, HttpServletRequest request) {
        var message = exception instanceof ResourceConflictException
            ? exception.getMessage() : "The request conflicts with existing data";
        return build(HttpStatus.CONFLICT, message, request, List.of());
    }

    @ExceptionHandler({StaleResourceException.class, ObjectOptimisticLockingFailureException.class})
    public ResponseEntity<ApiError> handleStaleResource(Exception exception, HttpServletRequest request) {
        var message = exception instanceof StaleResourceException
            ? exception.getMessage() : "The resource was updated by another request";
        return build(HttpStatus.CONFLICT, message, request, List.of());
    }

    @ExceptionHandler({InvalidRequestException.class, HttpMessageNotReadableException.class,
        MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiError> handleBadRequest(Exception exception, HttpServletRequest request) {
        var message = exception instanceof InvalidRequestException
            ? exception.getMessage() : "The request could not be parsed";
        return build(HttpStatus.BAD_REQUEST, message, request, List.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleInvalidArguments(MethodArgumentNotValidException exception,
                                                            HttpServletRequest request) {
        var violations = exception.getBindingResult().getFieldErrors().stream()
            .map(error -> new FieldViolation(error.getField(), error.getDefaultMessage()))
            .toList();
        return build(HttpStatus.BAD_REQUEST, "Request validation failed", request, violations);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiError> handleMethodValidation(HandlerMethodValidationException exception,
                                                            HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "Request validation failed", request,
            toFieldViolations(exception.getParameterValidationResults()));
    }

    @ExceptionHandler(MethodValidationException.class)
    public ResponseEntity<ApiError> handleMethodValidation(MethodValidationException exception,
                                                            HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "Request validation failed", request,
            toFieldViolations(exception.getParameterValidationResults()));
    }

    private List<FieldViolation> toFieldViolations(List<ParameterValidationResult> results) {
        return results.stream()
            .flatMap(result -> result.getResolvableErrors().stream().map(error -> {
                var parameterName = result.getMethodParameter().getParameterName();
                var field = parameterName == null ? "request" : parameterName;
                if (result.getContainerIndex() != null) {
                    field += "[" + result.getContainerIndex() + "]";
                }
                return new FieldViolation(field, error.getDefaultMessage());
            }))
            .toList();
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiError> handleConstraintViolation(ConstraintViolationException exception,
                                                               HttpServletRequest request) {
        var violations = exception.getConstraintViolations().stream()
            .map(error -> new FieldViolation(error.getPropertyPath().toString(), error.getMessage()))
            .toList();
        return build(HttpStatus.BAD_REQUEST, "Request validation failed", request, violations);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(Exception exception, HttpServletRequest request) {
        LOGGER.error("Unhandled request failure", exception);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred", request, List.of());
    }

    private ResponseEntity<ApiError> build(HttpStatus status, String message, HttpServletRequest request,
                                           List<FieldViolation> violations) {
        var body = new ApiError(Instant.now(), status.value(), status.getReasonPhrase(), message,
            request.getRequestURI(), MDC.get("correlationId"), violations);
        return ResponseEntity.status(status).body(body);
    }
}

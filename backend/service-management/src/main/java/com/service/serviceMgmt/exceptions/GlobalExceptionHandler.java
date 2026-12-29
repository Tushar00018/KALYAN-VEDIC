package com.service.serviceMgmt.exceptions;

import com.common.common_module.exception.BusinessException;
import com.common.common_module.response.ApiResponse;
import com.common.common_module.response.ErrorResponse;
import com.common.common_module.utility.Constants;
import com.common.common_module.utility.TracingSupport;
import com.common.common_module.utility.UtilityMethods;
import com.mongodb.MongoWriteException;
import io.micrometer.tracing.Tracer;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice(basePackages = "com.service.serviceMgmt.controller")
public class GlobalExceptionHandler {

    private final Tracer tracer;

    public GlobalExceptionHandler() {
        this.tracer = null;
    }

    @Autowired
    public GlobalExceptionHandler(ObjectProvider<Tracer> tracerProvider) {
        this.tracer = tracerProvider != null ? tracerProvider.getIfAvailable() : null;
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusinessException(
            BusinessException ex,
            HttpServletRequest request) {

        HttpStatus status = HttpStatus.resolve(ex.getHttpStatus());
        if (status == null) {
            status = HttpStatus.BAD_REQUEST;
        }
        if (status.is5xxServerError()) {
            TracingSupport.recordError(tracer, ex);
        }

        ErrorResponse error = ErrorResponse.builder()
                .code(ex.getCode())
                .message(ex.getMessage())
                .path(request.getRequestURI())
                .timestamp(Instant.now().toString())
                .build();

        ApiResponse<Void> response = ApiResponse.<Void>builder()
                .success(false)
                .correlationId(MDC.get(Constants.MDC_CORRELATION_ID))
                .traceId(TracingSupport.currentTraceId(tracer))
                .error(error)
                .build();

        log.warn("Business exception [code={}, status={}]: {}", ex.getCode(), status.value(), ex.getMessage());
        return ResponseEntity.status(status).body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGenericException(
            Exception ex,
            HttpServletRequest request) {

        TracingSupport.recordError(tracer, ex);

        ErrorResponse error = ErrorResponse.builder()
                .code("INTERNAL_SERVER_ERROR")
                .message("Something went wrong")
                .path(request.getRequestURI())
                .timestamp(Instant.now().toString())
                .build();

        ApiResponse<Void> response = ApiResponse.<Void>builder()
                .success(false)
                .correlationId(MDC.get(Constants.MDC_CORRELATION_ID))
                .traceId(TracingSupport.currentTraceId(tracer))
                .error(error)
                .build();

        log.error("Unhandled exception on path={}", request.getRequestURI(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleConstraintViolation(
            ConstraintViolationException ex,
            HttpServletRequest request) {

        String message = ex.getConstraintViolations().stream()
                .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                .collect(Collectors.joining(", "));
        ErrorResponse error = ErrorResponse.builder()
                .code("CONSTRAINT_VIOLATION")
                .message(message)
                .path(request.getRequestURI())
                .timestamp(Instant.now().toString())
                .build();

        ApiResponse<Void> response = ApiResponse.<Void>builder()
                .success(false)
                .correlationId(MDC.get(Constants.MDC_CORRELATION_ID))
                .traceId(TracingSupport.currentTraceId(tracer))
                .error(error)
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleDataIntegrityViolation(
            DataIntegrityViolationException ex,
            HttpServletRequest request) {

        Throwable root = NestedExceptionUtils.getMostSpecificCause(ex);

        String message = "Data integrity violation";
        HttpStatus status = HttpStatus.BAD_REQUEST;
        if (root instanceof MongoWriteException mongoEx
                && mongoEx.getError().getCode() == 11000) {

            status = HttpStatus.CONFLICT;
            String rawMessage = mongoEx.getError().getMessage();
            String field = UtilityMethods.extractMongoDuplicateField(rawMessage);

            if (field != null) {
                message = field.substring(0, 1).toUpperCase() + field.substring(1) + " already exists";
            } else {
                message = "Duplicate value already exists";
            }
        }
        ErrorResponse error = ErrorResponse.builder()
                .code("DATA_INTEGRITY_VIOLATION")
                .message(message)
                .path(request.getRequestURI())
                .timestamp(Instant.now().toString())
                .build();

        ApiResponse<Void> response = ApiResponse.<Void>builder()
                .success(false)
                .correlationId(MDC.get(Constants.MDC_CORRELATION_ID))
                .traceId(TracingSupport.currentTraceId(tracer))
                .error(error)
                .build();

        return ResponseEntity.status(status).body(response);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidationErrors(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {
        Map<String, String> errors = new HashMap<>();

        ex.getBindingResult()
                .getFieldErrors()
                .forEach(error -> errors.put(error.getField(), error.getDefaultMessage()));

        ex.getBindingResult()
                .getGlobalErrors()
                .forEach(error -> errors.put(error.getObjectName(), error.getDefaultMessage()));

        ErrorResponse errorResponse = ErrorResponse.builder()
                .code("ARGUMENT_VIOLATION")
                .message("Validation failed")
                .failedValidations(errors)
                .path(request.getRequestURI())
                .timestamp(Instant.now().toString())
                .build();

        ApiResponse<Void> response = ApiResponse.<Void>builder()
                .success(Boolean.FALSE)
                .correlationId(MDC.get(Constants.MDC_CORRELATION_ID))
                .traceId(TracingSupport.currentTraceId(tracer))
                .error(errorResponse)
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<ApiResponse<Void>> handleNoElementException(
            NoSuchElementException ex,
            HttpServletRequest request) {

        ErrorResponse error = ErrorResponse.builder()
                .code("NO_ELEMENT_FOUND")
                .message(ex.getMessage())
                .path(request.getRequestURI())
                .timestamp(Instant.now().toString())
                .build();

        ApiResponse<Void> response = ApiResponse.<Void>builder()
                .success(false)
                .correlationId(MDC.get(Constants.MDC_CORRELATION_ID))
                .traceId(TracingSupport.currentTraceId(tracer))
                .error(error)
                .build();

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }
}

package com.booking.booking_service.exceptions;

import com.common.common_module.exception.BusinessException;
import com.common.common_module.response.ApiResponse;
import com.common.common_module.response.ErrorResponse;
import com.common.common_module.utility.Constants;
import com.common.common_module.utility.TracingSupport;
import io.micrometer.tracing.Tracer;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice(basePackages = "com.booking.booking_service.controller")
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
    public ResponseEntity<ApiResponse<Void>> handleBusinessException(BusinessException ex, HttpServletRequest request) {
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
        return ResponseEntity.status(status).body(ApiResponse.<Void>builder()
                .success(false)
                .correlationId(MDC.get(Constants.MDC_CORRELATION_ID))
                .traceId(TracingSupport.currentTraceId(tracer))
                .error(error)
                .build());
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ApiResponse<Void>> handleOptimisticLock(ObjectOptimisticLockingFailureException ex, HttpServletRequest request) {
        ErrorResponse error = ErrorResponse.builder()
                .code("CONCURRENT_MODIFICATION")
                .message("Another update occurred concurrently. Please refresh and try again.")
                .path(request.getRequestURI())
                .timestamp(Instant.now().toString())
                .build();
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiResponse.<Void>builder()
                .success(false)
                .correlationId(MDC.get(Constants.MDC_CORRELATION_ID))
                .traceId(TracingSupport.currentTraceId(tracer))
                .error(error)
                .build());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleDataIntegrity(DataIntegrityViolationException ex, HttpServletRequest request) {
        ErrorResponse error = ErrorResponse.builder()
                .code("CONFLICT")
                .message("Duplicate or conflicting booking/payment record")
                .path(request.getRequestURI())
                .timestamp(Instant.now().toString())
                .build();
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiResponse.<Void>builder()
                .success(false)
                .correlationId(MDC.get(Constants.MDC_CORRELATION_ID))
                .traceId(TracingSupport.currentTraceId(tracer))
                .error(error)
                .build());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(err -> errors.put(err.getField(), err.getDefaultMessage()));
        ErrorResponse error = ErrorResponse.builder()
                .code("ARGUMENT_VIOLATION")
                .message("Validation failed")
                .failedValidations(errors)
                .path(request.getRequestURI())
                .timestamp(Instant.now().toString())
                .build();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponse.<Void>builder()
                .success(false)
                .correlationId(MDC.get(Constants.MDC_CORRELATION_ID))
                .traceId(TracingSupport.currentTraceId(tracer))
                .error(error)
                .build());
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleConstraint(ConstraintViolationException ex, HttpServletRequest request) {
        String msg = ex.getConstraintViolations().stream()
                .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                .collect(Collectors.joining(", "));
        ErrorResponse error = ErrorResponse.builder()
                .code("CONSTRAINT_VIOLATION")
                .message(msg)
                .path(request.getRequestURI())
                .timestamp(Instant.now().toString())
                .build();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponse.<Void>builder()
                .success(false)
                .correlationId(MDC.get(Constants.MDC_CORRELATION_ID))
                .traceId(TracingSupport.currentTraceId(tracer))
                .error(error)
                .build());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGeneric(Exception ex, HttpServletRequest request) {
        log.error("Unhandled exception in booking-service path={}", request.getRequestURI(), ex);
        TracingSupport.recordError(tracer, ex);
        ErrorResponse error = ErrorResponse.builder()
                .code("INTERNAL_SERVER_ERROR")
                .message("Something went wrong")
                .path(request.getRequestURI())
                .timestamp(Instant.now().toString())
                .build();
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ApiResponse.<Void>builder()
                .success(false)
                .correlationId(MDC.get(Constants.MDC_CORRELATION_ID))
                .traceId(TracingSupport.currentTraceId(tracer))
                .error(error)
                .build());
    }
}

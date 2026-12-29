package com.notification.notification_service.exceptions;

import com.common.common_module.exception.BusinessException;
import com.common.common_module.response.ApiResponse;
import com.common.common_module.response.ErrorResponse;
import com.common.common_module.utility.Constants;
import com.common.common_module.utility.TracingSupport;
import io.micrometer.tracing.Tracer;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;

@Slf4j
@RestControllerAdvice(basePackages = "com.notification.notification_service.controller")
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
        return ResponseEntity.status(status).body(ApiResponse.<Void>builder()
                .success(false)
                .correlationId(MDC.get(Constants.MDC_CORRELATION_ID))
                .traceId(TracingSupport.currentTraceId(tracer))
                .error(ErrorResponse.builder()
                        .code(ex.getCode())
                        .message(ex.getMessage())
                        .path(request.getRequestURI())
                        .timestamp(Instant.now().toString())
                        .build())
                .build());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGeneric(Exception ex, HttpServletRequest request) {
        log.error("Unhandled exception in notification-service", ex);
        TracingSupport.recordError(tracer, ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ApiResponse.<Void>builder()
                .success(false)
                .correlationId(MDC.get(Constants.MDC_CORRELATION_ID))
                .traceId(TracingSupport.currentTraceId(tracer))
                .error(ErrorResponse.builder()
                        .code("INTERNAL_SERVER_ERROR")
                        .message("Something went wrong")
                        .path(request.getRequestURI())
                        .timestamp(Instant.now().toString())
                        .build())
                .build());
    }
}

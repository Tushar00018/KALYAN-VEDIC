package com.notification.notification_service.filter;

import com.common.common_module.utility.Constants;
import com.common.common_module.utility.TracingSupport;
import io.micrometer.tracing.Tracer;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 5)
public class CorrelationIdFilter extends OncePerRequestFilter {

    private final Tracer tracer;

    public CorrelationIdFilter() {
        this.tracer = null;
    }

    @Autowired
    public CorrelationIdFilter(ObjectProvider<Tracer> tracerProvider) {
        this.tracer = tracerProvider != null ? tracerProvider.getIfAvailable() : null;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String correlationId = request.getHeader(Constants.HEADER_CORRELATION_ID);
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }
        String userId = request.getHeader(Constants.HEADER_USER_ID);
        MDC.put(Constants.MDC_CORRELATION_ID, correlationId);
        TracingSupport.tagCurrentSpan(tracer, "correlation.id", correlationId);
        if (userId != null && !userId.isBlank()) {
            MDC.put(Constants.MDC_USER_ID, userId);
            TracingSupport.tagCurrentSpan(tracer, "user.id", userId);
        }
        response.setHeader(Constants.HEADER_CORRELATION_ID, correlationId);
        String traceId = TracingSupport.currentTraceId(tracer);
        if (traceId != null) {
            response.setHeader(Constants.HEADER_TRACE_ID, traceId);
        }
        String spanId = TracingSupport.currentSpanId(tracer);
        if (spanId != null) {
            response.setHeader(Constants.HEADER_SPAN_ID, spanId);
        }
        try {
            filterChain.doFilter(request, response);
        } finally {
            MDC.remove(Constants.MDC_CORRELATION_ID);
            MDC.remove(Constants.MDC_USER_ID);
        }
    }
}

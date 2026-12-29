package com.gateway.api_gateway.filter;

import com.common.common_module.utility.Constants;
import com.common.common_module.utility.TracingSupport;
import io.micrometer.tracing.Tracer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 5)
public class LoggingFilter implements WebFilter {

    private final Tracer tracer;

    public LoggingFilter() {
        this.tracer = null;
    }

    public LoggingFilter(ObjectProvider<Tracer> tracerProvider) {
        this.tracer = tracerProvider != null ? tracerProvider.getIfAvailable() : null;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        long start = System.currentTimeMillis();
        ServerHttpRequest request = exchange.getRequest();

        String incomingCorrelationId = request.getHeaders().getFirst(Constants.HEADER_CORRELATION_ID);
        String correlationId = (incomingCorrelationId != null && !incomingCorrelationId.isBlank())
                ? incomingCorrelationId
                : UUID.randomUUID().toString();

        TracingSupport.tagCurrentSpan(tracer, "correlation.id", correlationId);
        String traceId = TracingSupport.currentTraceId(tracer);
        String spanId = TracingSupport.currentSpanId(tracer);

        ServerHttpRequest mutatedRequest = request.mutate()
                .header(Constants.HEADER_CORRELATION_ID, correlationId)
                .build();

        exchange.getResponse().getHeaders().set(Constants.HEADER_CORRELATION_ID, correlationId);
        if (traceId != null) {
            exchange.getResponse().getHeaders().set(Constants.HEADER_TRACE_ID, traceId);
        }
        if (spanId != null) {
            exchange.getResponse().getHeaders().set(Constants.HEADER_SPAN_ID, spanId);
        }

        log.info("[corrId={}, traceId={}, spanId={}] Request: {} {}",
                correlationId,
                traceId != null ? traceId : "-",
                spanId != null ? spanId : "-",
                request.getMethod(),
                request.getURI().getPath());

        return chain.filter(exchange.mutate().request(mutatedRequest).build())
                .doFinally(signalType -> {
                    long durationMs = System.currentTimeMillis() - start;
                    var statusCode = exchange.getResponse().getStatusCode();
                    String finalTraceId = traceId != null ? traceId : TracingSupport.currentTraceId(tracer);
                    String finalSpanId = spanId != null ? spanId : TracingSupport.currentSpanId(tracer);
                    log.info("[corrId={}, traceId={}, spanId={}] Response: {} {} -> {} in {} ms",
                            correlationId,
                            finalTraceId != null ? finalTraceId : "-",
                            finalSpanId != null ? finalSpanId : "-",
                            request.getMethod(),
                            request.getURI().getPath(),
                            statusCode != null ? statusCode.value() : "UNKNOWN",
                            durationMs);
                });
    }
}

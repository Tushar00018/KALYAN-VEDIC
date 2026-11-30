package com.gateway.api_gateway.filter;

import com.common.common_module.utility.Constants;
import lombok.extern.slf4j.Slf4j;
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
@Order(Ordered.HIGHEST_PRECEDENCE)
public class LoggingFilter implements WebFilter {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        long start = System.currentTimeMillis();
        ServerHttpRequest request = exchange.getRequest();

        String incomingCorrelationId = request.getHeaders().getFirst(Constants.HEADER_CORRELATION_ID);
        String correlationId = (incomingCorrelationId != null && !incomingCorrelationId.isBlank())
                ? incomingCorrelationId
                : UUID.randomUUID().toString();

        ServerHttpRequest mutatedRequest = request.mutate()
                .header(Constants.HEADER_CORRELATION_ID, correlationId)
                .build();

        exchange.getResponse().getHeaders().set(Constants.HEADER_CORRELATION_ID, correlationId);

        log.info("[corrId={}] Request: {} {}",
                correlationId,
                request.getMethod(),
                request.getURI().getPath());

        return chain.filter(exchange.mutate().request(mutatedRequest).build())
                .doFinally(signalType -> {
                    long durationMs = System.currentTimeMillis() - start;
                    var statusCode = exchange.getResponse().getStatusCode();
                    log.info("[corrId={}] Response: {} {} -> {} in {} ms",
                            correlationId,
                            request.getMethod(),
                            request.getURI().getPath(),
                            statusCode != null ? statusCode.value() : "UNKNOWN",
                            durationMs);
                });
    }
}

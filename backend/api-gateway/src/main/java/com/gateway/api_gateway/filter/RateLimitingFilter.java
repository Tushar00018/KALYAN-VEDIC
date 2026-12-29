package com.gateway.api_gateway.filter;

import com.common.common_module.response.ApiResponse;
import com.common.common_module.response.ErrorResponse;
import com.common.common_module.utility.Constants;
import com.common.common_module.utility.TracingSupport;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.tracing.Tracer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RateLimitingFilter implements WebFilter {

    private static final int MAX_BUCKETS = 10_000;

    private final boolean enabled;
    private final long generalCapacity;
    private final double generalRefillPerSecond;
    private final long authCapacity;
    private final double authRefillPerSecond;
    private final ObjectMapper objectMapper;
    private final Tracer tracer;

    private final ConcurrentHashMap<String, TokenBucket> buckets = new ConcurrentHashMap<>();
    private final AtomicLong lastCleanupNanos = new AtomicLong(System.nanoTime());

    public RateLimitingFilter(
            boolean enabled,
            long generalCapacity,
            double generalRefillPerSecond,
            long authCapacity,
            double authRefillPerSecond,
            ObjectMapper objectMapper
    ) {
        this(enabled, generalCapacity, generalRefillPerSecond, authCapacity, authRefillPerSecond, objectMapper, null);
    }

    @Autowired
    public RateLimitingFilter(
            @Value("${app.rate-limit.enabled:true}") boolean enabled,
            @Value("${app.rate-limit.general-capacity:120}") long generalCapacity,
            @Value("${app.rate-limit.general-refill-per-second:2.0}") double generalRefillPerSecond,
            @Value("${app.rate-limit.auth-capacity:25}") long authCapacity,
            @Value("${app.rate-limit.auth-refill-per-second:0.5}") double authRefillPerSecond,
            ObjectMapper objectMapper,
            ObjectProvider<Tracer> tracerProvider
    ) {
        this.enabled = enabled;
        this.generalCapacity = generalCapacity;
        this.generalRefillPerSecond = generalRefillPerSecond;
        this.authCapacity = authCapacity;
        this.authRefillPerSecond = authRefillPerSecond;
        this.objectMapper = objectMapper;
        this.tracer = tracerProvider != null ? tracerProvider.getIfAvailable() : null;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        if (!enabled || path.startsWith("/actuator")) {
            return chain.filter(exchange);
        }

        cleanupIfNeeded();

        boolean isAuthEndpoint = path.startsWith("/authService/session/login")
                || path.startsWith("/authService/session/register")
                || path.startsWith("/authService/session/reset-password");

        String clientIp = resolveClientIp(exchange);
        String tier = isAuthEndpoint ? "AUTH" : "GENERAL";
        String bucketKey = tier + ":" + clientIp;

        long capacity = isAuthEndpoint ? authCapacity : generalCapacity;
        double refillRate = isAuthEndpoint ? authRefillPerSecond : generalRefillPerSecond;

        TokenBucket bucket = buckets.computeIfAbsent(bucketKey, k -> new TokenBucket(capacity, refillRate));
        if (!bucket.tryConsume()) {
            log.warn("Rate limit exceeded for key={}, path={}", bucketKey, path);
            return writeRateLimitResponse(exchange, path);
        }

        return chain.filter(exchange);
    }

    private String resolveClientIp(ServerWebExchange exchange) {
        String forwardedFor = exchange.getRequest().getHeaders().getFirst("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }
        InetSocketAddress remote = exchange.getRequest().getRemoteAddress();
        return remote != null && remote.getAddress() != null ? remote.getAddress().getHostAddress() : "unknown";
    }

    private void cleanupIfNeeded() {
        long now = System.nanoTime();
        long prev = lastCleanupNanos.get();
        if (buckets.size() > MAX_BUCKETS && (now - prev) > 60_000_000_000L && lastCleanupNanos.compareAndSet(prev, now)) {
            long staleThreshold = now - 300_000_000_000L;
            buckets.entrySet().removeIf(entry -> entry.getValue().lastAccessNanos < staleThreshold);
        }
    }

    private Mono<Void> writeRateLimitResponse(ServerWebExchange exchange, String path) {
        var response = exchange.getResponse();
        response.setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        response.getHeaders().set("Retry-After", "10");

        String correlationId = exchange.getRequest().getHeaders().getFirst(Constants.HEADER_CORRELATION_ID);
        String traceId = TracingSupport.currentTraceId(tracer);
        ApiResponse<Void> body = ApiResponse.<Void>builder()
                .success(false)
                .correlationId(correlationId)
                .traceId(traceId)
                .error(ErrorResponse.builder()
                        .code("RATE_LIMIT_EXCEEDED")
                        .message("Too many requests. Please try again in a few seconds.")
                        .path(path)
                        .timestamp(Instant.now().toString())
                        .build())
                .build();

        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsBytes(body);
        } catch (JsonProcessingException e) {
            bytes = "{\"success\":false,\"error\":{\"code\":\"RATE_LIMIT_EXCEEDED\",\"message\":\"Too many requests\"}}"
                    .getBytes(StandardCharsets.UTF_8);
        }
        DataBuffer buffer = response.bufferFactory().wrap(bytes);
        return response.writeWith(Mono.just(buffer));
    }

    private static final class TokenBucket {
        private final long capacity;
        private final double refillPerNano;
        private double tokens;
        private long lastRefillNanos;
        private volatile long lastAccessNanos;

        TokenBucket(long capacity, double refillPerSecond) {
            this.capacity = capacity;
            this.refillPerNano = refillPerSecond / 1_000_000_000.0;
            this.tokens = capacity;
            long now = System.nanoTime();
            this.lastRefillNanos = now;
            this.lastAccessNanos = now;
        }

        synchronized boolean tryConsume() {
            long now = System.nanoTime();
            this.lastAccessNanos = now;
            double elapsed = Math.max(0L, now - lastRefillNanos);
            tokens = Math.min(capacity, tokens + elapsed * refillPerNano);
            lastRefillNanos = now;
            if (tokens >= 1.0) {
                tokens -= 1.0;
                return true;
            }
            return false;
        }
    }
}

package com.common.common_module.resilience;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Resilience4j-backed {@link CircuitBreakerExecutor} that resolves circuit breakers
 * dynamically by name from {@link CircuitBreakerRegistry}.
 */
@Slf4j
@RequiredArgsConstructor
public class Resilience4jCircuitBreakerExecutor implements CircuitBreakerExecutor {

    private final CircuitBreakerRegistry circuitBreakerRegistry;

    @Override
    public <T> T execute(String circuitName, Supplier<T> supplier, Function<Throwable, T> fallback) {
        Objects.requireNonNull(circuitName, "circuitName must not be null");
        Objects.requireNonNull(supplier, "supplier must not be null");
        Objects.requireNonNull(fallback, "fallback must not be null");

        CircuitBreaker circuitBreaker = circuitBreakerRegistry.circuitBreaker(circuitName);
        Supplier<T> decorated = CircuitBreaker.decorateSupplier(circuitBreaker, supplier);
        try {
            return decorated.get();
        } catch (Throwable ex) {
            log.warn("Circuit breaker '{}' triggered fallback (state={}): {}",
                    circuitName, circuitBreaker.getState(), ex.getMessage());
            return fallback.apply(ex);
        }
    }

    @Override
    public <T> T execute(String circuitName, Supplier<T> supplier) {
        Objects.requireNonNull(circuitName, "circuitName must not be null");
        Objects.requireNonNull(supplier, "supplier must not be null");

        CircuitBreaker circuitBreaker = circuitBreakerRegistry.circuitBreaker(circuitName);
        return CircuitBreaker.decorateSupplier(circuitBreaker, supplier).get();
    }
}

package com.common.common_module.resilience;

import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Abstraction for executing operations protected by a named circuit breaker.
 * Follows Dependency Inversion and Interface Segregation principles so callers
 * depend on this contract rather than a specific resilience library.
 */
public interface CircuitBreakerExecutor {

    /**
     * Executes {@code supplier} inside the named circuit breaker, invoking {@code fallback}
     * if the call fails or the circuit is open.
     */
    <T> T execute(String circuitName, Supplier<T> supplier, Function<Throwable, T> fallback);

    /**
     * Executes {@code supplier} inside the named circuit breaker without a fallback.
     */
    <T> T execute(String circuitName, Supplier<T> supplier);
}

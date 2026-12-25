package com.common.common_module.resilience;

import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

/**
 * Spring Boot auto-configuration that exposes {@link CircuitBreakerExecutor}
 * whenever a Resilience4j {@link CircuitBreakerRegistry} is present.
 */
@AutoConfiguration
@ConditionalOnBean(CircuitBreakerRegistry.class)
public class ResilienceAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(CircuitBreakerExecutor.class)
    public CircuitBreakerExecutor circuitBreakerExecutor(CircuitBreakerRegistry circuitBreakerRegistry) {
        return new Resilience4jCircuitBreakerExecutor(circuitBreakerRegistry);
    }
}

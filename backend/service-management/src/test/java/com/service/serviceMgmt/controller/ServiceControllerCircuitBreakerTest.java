package com.service.serviceMgmt.controller;

import com.common.common_module.resilience.ResilienceAutoConfiguration;
import com.service.serviceMgmt.filter.RequestIdentityResolver;
import com.service.serviceMgmt.service.ServiceApplicationService;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.springboot3.circuitbreaker.autoconfigure.CircuitBreakerAutoConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.aop.AopAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ServiceController.class)
@ImportAutoConfiguration({AopAutoConfiguration.class, CircuitBreakerAutoConfiguration.class, ResilienceAutoConfiguration.class})
@TestPropertySource(properties = {
        "resilience4j.circuitbreaker.instances.serviceDiscovery.slidingWindowSize=4",
        "resilience4j.circuitbreaker.instances.serviceDiscovery.minimumNumberOfCalls=4",
        "resilience4j.circuitbreaker.instances.serviceDiscovery.failureRateThreshold=50"
})
class ServiceControllerCircuitBreakerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CircuitBreakerRegistry circuitBreakerRegistry;

    @MockitoBean
    private ServiceApplicationService serviceApplicationService;

    @MockitoBean
    private RequestIdentityResolver identityResolver;

    @BeforeEach
    void resetCircuitBreaker() {
        circuitBreakerRegistry.circuitBreaker("serviceDiscovery").reset();
    }

    @Test
    void discoverServices_tripsCircuitBreakerAndReturnsFallbackResponse() throws Exception {
        when(serviceApplicationService.discoverServices(
                any(), any(), any(), any(), any(), any(), any(), any(),
                any(), any(), any(), any(), any(), anyInt(), anyInt()))
                .thenThrow(new RuntimeException("MongoDB connection timeout"));

        for (int i = 0; i < 4; i++) {
            mockMvc.perform(get("/service/discover"))
                    .andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("Service discovery is temporarily unavailable. Please try again shortly."))
                    .andExpect(jsonPath("$.data.content").isEmpty());
        }

        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker("serviceDiscovery");
        assertThat(cb.getState()).isEqualTo(CircuitBreaker.State.OPEN);
    }
}

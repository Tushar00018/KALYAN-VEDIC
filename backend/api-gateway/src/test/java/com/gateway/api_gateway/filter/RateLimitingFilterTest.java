package com.gateway.api_gateway.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class RateLimitingFilterTest {

    @Test
    void shouldReturn429WhenBucketExhausted() {
        RateLimitingFilter filter = new RateLimitingFilter(true, 5, 0.1, 2, 0.01, new ObjectMapper());
        WebFilterChain chain = ex -> Mono.empty();

        for (int i = 0; i < 2; i++) {
            MockServerWebExchange ex = MockServerWebExchange.from(
                    MockServerHttpRequest.post("/authService/session/login").build());
            StepVerifier.create(filter.filter(ex, chain)).verifyComplete();
            assertNull(ex.getResponse().getStatusCode());
        }

        MockServerWebExchange blocked = MockServerWebExchange.from(
                MockServerHttpRequest.post("/authService/session/login").build());
        StepVerifier.create(filter.filter(blocked, chain)).verifyComplete();
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, blocked.getResponse().getStatusCode());
        assertEquals("10", blocked.getResponse().getHeaders().getFirst("Retry-After"));
    }
}

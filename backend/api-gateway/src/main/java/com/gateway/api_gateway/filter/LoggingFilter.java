package com.gateway.api_gateway.filter;

import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.http.server.reactive.ServerHttpRequest;

@Configuration
@Slf4j
public class LoggingFilter {

    @Bean
    public GlobalFilter logRequestAndResponse() {

        return (exchange, chain) -> {
            long start = System.currentTimeMillis();
            ServerHttpRequest request = exchange.getRequest();
            return chain.filter(exchange).then(
                    Mono.fromRunnable(() -> {
                        long executionTime = System.currentTimeMillis() - start;
                        var response = exchange.getResponse();

                        log.info("[{}, {}, {}], Executed in {} ms", request.getMethod(), response.getStatusCode(), request.getURI().getPath(), executionTime);
                    })
            );
        };
    }
}

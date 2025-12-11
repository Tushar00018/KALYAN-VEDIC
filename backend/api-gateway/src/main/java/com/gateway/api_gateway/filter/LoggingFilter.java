package com.gateway.api_gateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.http.server.reactive.ServerHttpRequest;

@Slf4j
@Configuration
public class LoggingFilter {

    @Bean
    public GlobalFilter logRequestAndResponse() {
        return (exchange, chain) -> {

            long start = System.currentTimeMillis();
            ServerHttpRequest request = exchange.getRequest();

            log.info("Request: {} {}",
                    request.getMethod(),
                    request.getURI().getPath());

            return chain.filter(exchange)
                    .doOnSuccess(aVoid -> {
                        long time = System.currentTimeMillis() - start;
                        var response = exchange.getResponse();

                        log.info("Response: {} {} in {} ms",
                                response.getStatusCode(),
                                request.getURI().getPath(),
                                time);
                    });
        };
    }
}


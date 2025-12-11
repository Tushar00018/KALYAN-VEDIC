package com.gateway.api_gateway.config;

import com.common.common_module.utility.JwtUtil;
import com.gateway.api_gateway.filter.JwtAuthFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class Config {

    @Bean
    public JwtUtil jwtUtil(
            @Value("${SECRET_KEY}") String secretKey,
            @Value("${EXPIRATION_TIME}") long expiration,
            @Value("${REFRESH_TOKEN_EXPIRATION_TIME}") long refreshExp
    ) {
        return new JwtUtil(secretKey, expiration, refreshExp);
    }

}

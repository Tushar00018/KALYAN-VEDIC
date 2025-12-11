package com.auth.auth_service.config;

import com.common.common_module.utility.JwtUtil;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CommonConfig {

    @Bean
    public JwtUtil jwtUtil(
            @Value("${SECRET_KEY}") String secretKey,
            @Value("${EXPIRATION_TIME}") long expiration,
            @Value("${REFRESH_TOKEN_EXPIRATION_TIME}") long refreshExp
    ) {
        return new JwtUtil(secretKey, expiration, refreshExp);
    }

    @Bean
    public ModelMapper modelMapper() {
        return new ModelMapper();
    }
}

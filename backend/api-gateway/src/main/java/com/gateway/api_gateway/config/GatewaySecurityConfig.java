package com.gateway.api_gateway.config;

import com.common.common_module.response.ApiResponse;
import com.common.common_module.response.ErrorResponse;
import com.common.common_module.utility.Constants;
import com.common.common_module.utility.TracingSupport;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gateway.api_gateway.filter.JwtAuthFilter;
import io.micrometer.tracing.Tracer;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

@Configuration
@EnableWebFluxSecurity
@RequiredArgsConstructor
public class GatewaySecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final ObjectMapper objectMapper;
    private final ObjectProvider<Tracer> tracerProvider;

    @Bean
    public SecurityWebFilterChain securityFilterChain(ServerHttpSecurity http) {

        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .cors(Customizer.withDefaults())
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((swe, e) ->
                                writeError(swe, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Authentication required"))
                        .accessDeniedHandler((swe, e) ->
                                writeError(swe, HttpStatus.FORBIDDEN, "FORBIDDEN", "Access denied"))
                )
                .authorizeExchange(exchange -> exchange
                        .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .pathMatchers("/actuator/**").permitAll()
                        .pathMatchers(
                                "/authService/session/login",
                                "/authService/session/register",
                                "/authService/session/logout",
                                "/authService/session/forgot-password/**"
                        ).permitAll()
                        .pathMatchers("/authService/session/user/**", "/authService/session/admin/**").hasRole("ADMIN")
                        .pathMatchers(HttpMethod.GET,
                                "/serviceMgmt/service",
                                "/serviceMgmt/service/discover",
                                "/serviceMgmt/service/search",
                                "/serviceMgmt/service/id/**",
                                "/serviceMgmt/service/*/reviews",
                                "/serviceMgmt/service/*",
                                "/bookingService/api/v1/availability/**"
                        ).permitAll()
                        .pathMatchers(HttpMethod.POST, "/bookingService/api/v1/payments/webhook/**").permitAll()
                        .pathMatchers("/serviceMgmt/service/loadElasticData").hasRole("ADMIN")
                        .anyExchange().authenticated()
                )
                .addFilterAt(jwtAuthFilter, SecurityWebFiltersOrder.AUTHENTICATION)
                .build();
    }

    private Mono<Void> writeError(ServerWebExchange exchange, HttpStatus status, String code, String message) {
        var response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        String correlationId = exchange.getRequest().getHeaders().getFirst(Constants.HEADER_CORRELATION_ID);
        String traceId = TracingSupport.currentTraceId(tracerProvider.getIfAvailable());
        ApiResponse<Void> body = ApiResponse.<Void>builder()
                .success(false)
                .correlationId(correlationId)
                .traceId(traceId)
                .error(ErrorResponse.builder()
                        .code(code)
                        .message(message)
                        .path(exchange.getRequest().getPath().value())
                        .timestamp(Instant.now().toString())
                        .build())
                .build();

        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsBytes(body);
        } catch (JsonProcessingException e) {
            bytes = ("{\"success\":false,\"error\":{\"code\":\"" + code + "\",\"message\":\"" + message + "\"}}")
                    .getBytes(StandardCharsets.UTF_8);
        }
        DataBuffer buffer = response.bufferFactory().wrap(bytes);
        return response.writeWith(Mono.just(buffer));
    }
}

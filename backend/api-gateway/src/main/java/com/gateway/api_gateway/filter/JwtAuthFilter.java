package com.gateway.api_gateway.filter;

import com.common.common_module.utility.Constants;
import com.common.common_module.utility.JwtUtil;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpCookie;
import org.springframework.http.ResponseCookie;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;

import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class JwtAuthFilter implements WebFilter {

    private final JwtUtil jwt;
    private final long EXPIRATION_TIME;

    public JwtAuthFilter(
            JwtUtil jwt,
            @Value("${EXPIRATION_TIME}") long tokenExpiration)
    {
        this.jwt = jwt;
        this.EXPIRATION_TIME = tokenExpiration;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {

        ServerHttpRequest request = exchange.getRequest();
        ServerHttpResponse response = exchange.getResponse();
        if (request.getPath().value().startsWith("/authService/")) {
            return chain.filter(exchange);
        }
        HttpCookie accessTokenCookie = exchange.getRequest()
                .getCookies()
                .getFirst(Constants.ACCESS_TOKEN);

        HttpCookie accessRefreshToken = exchange.getRequest()
                .getCookies()
                .getFirst(Constants.REFRESH_TOKEN);


        if (accessTokenCookie != null && accessRefreshToken != null) {

            String token = accessTokenCookie.getValue();
            String refreshToken = accessRefreshToken.getValue();
            if (jwt.validateToken(token)) {
                Date expirationDate = jwt.extractClaims(token).getExpiration();
                long time = Duration.between(Instant.now(), expirationDate.toInstant()).toMinutes();
                Claims claimsData = jwt.extractClaims(token);
                String email = jwt.extractSubject(token);

                if (time <= 0 && jwt.validateToken(refreshToken)) {
                    Map<String, String> userDetails = Map.of(
                            Constants.EMAIL, email,
                            Constants.USER_ID, claimsData.get(Constants.USER_ID).toString(),
                            Constants.ROLE, claimsData.get(Constants.ROLE).toString()
                    );
                    String newToken = jwt.generateNewToken(userDetails);
                    ResponseCookie accessToken = ResponseCookie.from(Constants.ACCESS_TOKEN, newToken)
                            .httpOnly(Boolean.TRUE)
                            .secure(Boolean.TRUE)
                            .path("/")
                            .sameSite("None")
                            .maxAge(EXPIRATION_TIME/1000)
                            .build();
                    response.addCookie(accessToken);
                }

                String userEmail = jwt.extractSubject(token);
                Claims claims = jwt.extractClaims(token);
                String role = (String) claims.get(Constants.ROLE);

                List<GrantedAuthority> authorities =
                        List.of(new SimpleGrantedAuthority(role));

                UsernamePasswordAuthenticationToken auth =
                        new UsernamePasswordAuthenticationToken(userEmail, null, authorities);

                log.info("Authenticated successfully with USERNAME: {}", userEmail);
                return chain.filter(exchange)
                        .contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth));
            } else {
                log.error("Invalid token");
            }
        }

        return chain.filter(exchange);
    }
}

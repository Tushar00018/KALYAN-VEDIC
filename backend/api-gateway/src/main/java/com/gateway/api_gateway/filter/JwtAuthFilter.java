package com.gateway.api_gateway.filter;

import com.common.common_module.utility.Constants;
import com.common.common_module.utility.JwtUtil;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpCookie;
import org.springframework.http.HttpHeaders;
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
    private final long expirationTimeMs;
    private final boolean cookieSecure;
    private final String cookieSameSite;

    public JwtAuthFilter(
            JwtUtil jwt,
            @Value("${EXPIRATION_TIME:180000}") long tokenExpiration,
            @Value("${app.cookie.secure:false}") boolean cookieSecure,
            @Value("${app.cookie.same-site:Lax}") String cookieSameSite
    ) {
        this.jwt = jwt;
        this.expirationTimeMs = tokenExpiration;
        this.cookieSecure = cookieSecure;
        this.cookieSameSite = cookieSameSite;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        ServerHttpResponse response = exchange.getResponse();

        // Always strip client-supplied identity headers to prevent header spoofing
        ServerHttpRequest sanitizedRequest = request.mutate()
                .headers(headers -> {
                    headers.remove(Constants.HEADER_USER_ID);
                    headers.remove(Constants.HEADER_USER_EMAIL);
                    headers.remove(Constants.HEADER_USER_ROLE);
                })
                .build();

        String path = sanitizedRequest.getPath().value();
        if (path.startsWith("/actuator")) {
            return chain.filter(exchange.mutate().request(sanitizedRequest).build());
        }

        String accessToken = resolveAccessToken(sanitizedRequest);
        HttpCookie refreshCookie = sanitizedRequest.getCookies().getFirst(Constants.REFRESH_TOKEN);
        String refreshToken = refreshCookie != null ? refreshCookie.getValue() : null;

        Claims authenticatedClaims = null;

        if (accessToken != null && jwt.validateToken(accessToken)) {
            authenticatedClaims = jwt.extractClaims(accessToken);

            // Proactive refresh when access token is close to expiration
            Date expirationDate = authenticatedClaims.getExpiration();
            long remainingSeconds = Duration.between(Instant.now(), expirationDate.toInstant()).toSeconds();
            if (remainingSeconds <= 60 && isValidRefreshToken(refreshToken)) {
                issueRefreshedCookie(response, authenticatedClaims);
            }
        } else if (isValidRefreshToken(refreshToken)) {
            // Access token expired or absent, but refresh token is valid: seamlessly refresh access token
            authenticatedClaims = jwt.extractClaims(refreshToken);
            issueRefreshedCookie(response, authenticatedClaims);
            log.debug("Refreshed expired/missing access token for subject={}", authenticatedClaims.getSubject());
        }

        if (authenticatedClaims == null) {
            return chain.filter(exchange.mutate().request(sanitizedRequest).build());
        }

        String userEmail = authenticatedClaims.getSubject();
        Object userIdObj = authenticatedClaims.get(Constants.USER_ID);
        Object roleObj = authenticatedClaims.get(Constants.ROLE);
        String userId = userIdObj != null ? userIdObj.toString() : "";
        String role = roleObj != null ? roleObj.toString() : "USER";

        List<GrantedAuthority> authorities = List.of(
                new SimpleGrantedAuthority("ROLE_" + role),
                new SimpleGrantedAuthority(role)
        );

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(userEmail, null, authorities);

        ServerHttpRequest authenticatedRequest = sanitizedRequest.mutate()
                .header(Constants.HEADER_USER_ID, userId)
                .header(Constants.HEADER_USER_EMAIL, userEmail != null ? userEmail : "")
                .header(Constants.HEADER_USER_ROLE, role)
                .build();

        return chain.filter(exchange.mutate().request(authenticatedRequest).build())
                .contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth));
    }

    private String resolveAccessToken(ServerHttpRequest request) {
        HttpCookie accessTokenCookie = request.getCookies().getFirst(Constants.ACCESS_TOKEN);
        if (accessTokenCookie != null && !accessTokenCookie.getValue().isBlank()) {
            return accessTokenCookie.getValue();
        }
        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7).trim();
        }
        return null;
    }

    private boolean isValidRefreshToken(String refreshToken) {
        return refreshToken != null
                && !refreshToken.isBlank()
                && jwt.validateToken(refreshToken)
                && jwt.isRefreshToken(refreshToken);
    }

    private void issueRefreshedCookie(ServerHttpResponse response, Claims claims) {
        String email = claims.getSubject();
        String userId = claims.get(Constants.USER_ID) != null ? claims.get(Constants.USER_ID).toString() : "";
        String role = claims.get(Constants.ROLE) != null ? claims.get(Constants.ROLE).toString() : "USER";

        Map<String, String> userDetails = Map.of(
                Constants.EMAIL, email != null ? email : "",
                Constants.USER_ID, userId,
                Constants.ROLE, role
        );
        String newToken = jwt.generateNewToken(userDetails);
        ResponseCookie refreshedCookie = ResponseCookie.from(Constants.ACCESS_TOKEN, newToken)
                .httpOnly(true)
                .secure(cookieSecure)
                .path("/")
                .sameSite(cookieSameSite)
                .maxAge(Math.max(1, expirationTimeMs / 1000))
                .build();
        response.addCookie(refreshedCookie);
    }
}

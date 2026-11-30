package com.gateway.api_gateway.filter;

import com.common.common_module.enums.UserStatus;
import com.common.common_module.enums.UserType;
import com.common.common_module.model.UserDto;
import com.common.common_module.utility.Constants;
import com.common.common_module.utility.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpCookie;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class JwtAuthFilterTest {

    private static final String SECRET = "mySuperSecretKeyForJwt1092387456";

    @Test
    void shouldStripSpoofedHeadersAndPropagateVerifiedClaims() {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 300_000L, 600_000L);
        JwtAuthFilter filter = new JwtAuthFilter(jwtUtil, 300_000L, false, "Lax");

        UserDto user = new UserDto("u-100", "Rohan", "Verma", "rohan@example.com", "9999999999", UserType.USER, UserStatus.ACTIVE);
        String accessToken = jwtUtil.generateToken(user, false);

        MockServerHttpRequest request = MockServerHttpRequest.get("/bookingService/api/v1/bookings/my")
                .header(Constants.HEADER_USER_ID, "spoofed-admin")
                .header(Constants.HEADER_USER_ROLE, "ADMIN")
                .cookie(new org.springframework.http.HttpCookie(Constants.ACCESS_TOKEN, accessToken))
                .build();

        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        AtomicReference<String> downstreamUserId = new AtomicReference<>();
        AtomicReference<String> downstreamRole = new AtomicReference<>();
        AtomicReference<String> authName = new AtomicReference<>();

        WebFilterChain chain = ex -> ReactiveSecurityContextHolder.getContext()
                .doOnNext(ctx -> authName.set(ctx.getAuthentication().getName()))
                .then(Mono.fromRunnable(() -> {
                    downstreamUserId.set(ex.getRequest().getHeaders().getFirst(Constants.HEADER_USER_ID));
                    downstreamRole.set(ex.getRequest().getHeaders().getFirst(Constants.HEADER_USER_ROLE));
                }));

        StepVerifier.create(filter.filter(exchange, chain))
                .verifyComplete();

        assertEquals("u-100", downstreamUserId.get());
        assertEquals("USER", downstreamRole.get());
        assertEquals("rohan@example.com", authName.get());
    }

    @Test
    void shouldRefreshExpiredAccessTokenUsingValidRefreshToken() {
        JwtUtil expiredAccessUtil = new JwtUtil(SECRET, -5_000L, 600_000L);
        JwtUtil normalUtil = new JwtUtil(SECRET, 300_000L, 600_000L);
        JwtAuthFilter filter = new JwtAuthFilter(normalUtil, 300_000L, false, "Lax");

        UserDto user = new UserDto("u-200", "Meera", "Iyer", "meera@example.com", "8888888888", UserType.PROVIDER, UserStatus.ACTIVE);
        String expiredAccess = expiredAccessUtil.generateToken(user, false);
        String validRefresh = normalUtil.generateToken(user, true);

        MockServerHttpRequest request = MockServerHttpRequest.get("/serviceMgmt/service")
                .cookie(new HttpCookie(Constants.ACCESS_TOKEN, expiredAccess))
                .cookie(new HttpCookie(Constants.REFRESH_TOKEN, validRefresh))
                .build();

        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        AtomicReference<String> downstreamUserId = new AtomicReference<>();

        WebFilterChain chain = ex -> Mono.fromRunnable(() ->
                downstreamUserId.set(ex.getRequest().getHeaders().getFirst(Constants.HEADER_USER_ID)));

        StepVerifier.create(filter.filter(exchange, chain))
                .verifyComplete();

        assertEquals("u-200", downstreamUserId.get());
        assertNotNull(exchange.getResponse().getCookies().getFirst(Constants.ACCESS_TOKEN));
    }

    @Test
    void shouldNotAuthenticateSpoofedHeadersWithoutToken() {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 300_000L, 600_000L);
        JwtAuthFilter filter = new JwtAuthFilter(jwtUtil, 300_000L, false, "Lax");

        MockServerHttpRequest request = MockServerHttpRequest.get("/bookingService/api/v1/bookings/my")
                .header(Constants.HEADER_USER_ID, "attacker")
                .header(Constants.HEADER_USER_ROLE, "ADMIN")
                .build();

        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        AtomicReference<String> downstreamUserId = new AtomicReference<>();

        WebFilterChain chain = ex -> Mono.fromRunnable(() ->
                downstreamUserId.set(ex.getRequest().getHeaders().getFirst(Constants.HEADER_USER_ID)));

        StepVerifier.create(filter.filter(exchange, chain))
                .verifyComplete();

        assertNull(downstreamUserId.get());
    }
}

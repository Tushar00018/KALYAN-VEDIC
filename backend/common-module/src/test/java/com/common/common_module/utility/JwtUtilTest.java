package com.common.common_module.utility;

import com.common.common_module.enums.UserStatus;
import com.common.common_module.enums.UserType;
import com.common.common_module.model.UserDto;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    private static final String SECRET = "mySuperSecretKeyForJwt1092387456";

    @Test
    void shouldGenerateAndValidateAccessAndRefreshTokens() {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 60_000L, 600_000L);
        UserDto user = new UserDto("u1", "Aarav", "Sharma", "aarav@example.com", "9876543210", UserType.USER, UserStatus.ACTIVE);

        String accessToken = jwtUtil.generateToken(user, false);
        String refreshToken = jwtUtil.generateToken(user, true);

        assertTrue(jwtUtil.validateToken(accessToken));
        assertTrue(jwtUtil.validateToken(refreshToken));
        assertFalse(jwtUtil.isRefreshToken(accessToken));
        assertTrue(jwtUtil.isRefreshToken(refreshToken));

        Claims accessClaims = jwtUtil.extractClaims(accessToken);
        assertEquals("aarav@example.com", accessClaims.getSubject());
        assertEquals("u1", accessClaims.get(Constants.USER_ID));
        assertEquals("USER", accessClaims.get(Constants.ROLE).toString());
        assertNotNull(accessClaims.getId());
    }

    @Test
    void shouldParseExpiredTokenSignatureSafelyAndRejectTamperedToken() {
        JwtUtil shortLivedJwt = new JwtUtil(SECRET, -10_000L, 600_000L);
        UserDto user = new UserDto("u2", "Diya", "Patel", "diya@example.com", "9876543211", UserType.PROVIDER, UserStatus.ACTIVE);

        String expiredAccess = shortLivedJwt.generateToken(user, false);

        assertFalse(shortLivedJwt.validateToken(expiredAccess));
        assertTrue(shortLivedJwt.isTokenExpired(expiredAccess));

        Optional<Claims> parsed = shortLivedJwt.parseClaimsAllowExpired(expiredAccess);
        assertTrue(parsed.isPresent());
        assertEquals("diya@example.com", parsed.get().getSubject());
        assertEquals("u2", parsed.get().get(Constants.USER_ID));

        String tampered = expiredAccess.substring(0, expiredAccess.length() - 4) + "XXXX";
        assertTrue(shortLivedJwt.parseClaimsAllowExpired(tampered).isEmpty());
    }
}

package com.common.common_module.utility;

import com.common.common_module.model.UserDto;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class JwtUtil {

    private final Key key;
    private final long expirationTime;
    private final long refreshExpirationTime;

    public JwtUtil(String secretKey, long expirationTime, long refreshExpirationTime) {
        this.key = Keys.hmacShaKeyFor(secretKey.getBytes(StandardCharsets.UTF_8));
        this.expirationTime = expirationTime;
        this.refreshExpirationTime = refreshExpirationTime;
    }

    public String generateToken(UserDto user, boolean isRefreshToken) {
        long exp = isRefreshToken ? refreshExpirationTime : expirationTime;
        String tokenType = isRefreshToken ? Constants.TOKEN_TYPE_REFRESH : Constants.TOKEN_TYPE_ACCESS;

        Map<String, Object> claims = Map.of(
                Constants.USER_ID, user.getId(),
                Constants.ROLE, user.getType(),
                Constants.TOKEN_TYPE, tokenType
        );

        return Jwts.builder()
                .setId(UUID.randomUUID().toString())
                .setSubject(user.getEmail())
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + exp))
                .addClaims(claims)
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    public String generateNewToken(Map<String, String> userDetails) {
        Map<String, Object> claims = Map.of(
                Constants.USER_ID, userDetails.get(Constants.USER_ID),
                Constants.ROLE, userDetails.get(Constants.ROLE),
                Constants.TOKEN_TYPE, Constants.TOKEN_TYPE_ACCESS
        );
        return Jwts.builder()
                .setId(UUID.randomUUID().toString())
                .setSubject(userDetails.get(Constants.EMAIL))
                .addClaims(claims)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + expirationTime))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    public Claims extractClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    /**
     * Parses claims and verifies the cryptographic signature even if the token has expired.
     * Returns empty if the signature is invalid or the token is malformed.
     */
    public Optional<Claims> parseClaimsAllowExpired(String token) {
        try {
            return Optional.of(extractClaims(token));
        } catch (ExpiredJwtException ex) {
            return Optional.ofNullable(ex.getClaims());
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    public String extractSubject(String token) {
        return extractClaims(token).getSubject();
    }

    public boolean validateToken(String token) {
        try {
            Jwts.parserBuilder()
                    .setSigningKey(key)
                    .build()
                    .parseClaimsJws(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public boolean isTokenExpired(String token) {
        try {
            extractClaims(token);
            return false;
        } catch (ExpiredJwtException ex) {
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    public boolean isRefreshToken(String token) {
        try {
            Claims claims = extractClaims(token);
            Object type = claims.get(Constants.TOKEN_TYPE);
            // Backward compatibility: tokens issued before tokenType claim existed are accepted if valid
            return type == null || Constants.TOKEN_TYPE_REFRESH.equals(type.toString());
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }
}

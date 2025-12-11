package com.common.common_module.utility;

import com.common.common_module.model.UserDto;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;

import java.util.Date;
import java.util.Map;
import java.security.Key;

public class JwtUtil {

    private final Key key;
    private final long expirationTime;
    private final long refreshExpirationTime;

    public JwtUtil(String secretKey, long expirationTime, long refreshExpirationTime) {
        this.key = Keys.hmacShaKeyFor(secretKey.getBytes());
        this.expirationTime = expirationTime;
        this.refreshExpirationTime = refreshExpirationTime;
    }

    public String generateToken(UserDto user, boolean isRefreshToken) {
        long exp = isRefreshToken ? refreshExpirationTime : expirationTime;

        Map<String, Object> claims = Map.of(
                Constants.USER_ID, user.getId(),
                Constants.ROLE, user.getType()
        );

        return Jwts.builder()
                .setSubject(user.getEmail())
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + exp))
                .addClaims(claims)
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    public String generateNewToken (Map<String, String> userDetails) {
        Map<String, Object> claims = Map.of(
                Constants.USER_ID, userDetails.get(Constants.USER_ID),
                Constants.ROLE, userDetails.get(Constants.ROLE)
        );
        return Jwts.builder()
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
}

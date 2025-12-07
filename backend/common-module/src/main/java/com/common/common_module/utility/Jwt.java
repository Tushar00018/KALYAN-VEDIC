package com.common.common_module.utility;

import com.common.common_module.model.User;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import io.jsonwebtoken.SignatureAlgorithm;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;

import java.util.Map;
import java.util.Date;
import java.security.Key;

@Component
public class Jwt {

    @Value("${SECRET_KEY:mySuperSecretKeyForJwt1092387456}")
    private String SECRET_KEY;
    @Value("${EXPIRATION_TIME:86400000}")
    private long EXPIRATION_TIME;
    @Value("${REFRESH_TOKEN_EXPIRATION_TIME:604800000}")
    private long REFRESH_TOKEN_EXPIRATION_TIME;
    private Key KEY;

    @PostConstruct
    private void init() {
        this.KEY = Keys.hmacShaKeyFor(SECRET_KEY.getBytes());
    }

    public String generateToken(User user, Boolean isRefreshToken) {
        Map<String, Object> claims = Map.of(
                "userId", user.getId(),
                "role", user.getType()
        );
        return Jwts.builder()
                .setSubject(user.getEmail())
                .claim("userId", user.getId())
                .addClaims(claims)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + (isRefreshToken ? REFRESH_TOKEN_EXPIRATION_TIME : EXPIRATION_TIME)))
                .signWith(KEY, SignatureAlgorithm.HS256)
                .compact();
    }

    public Claims extractClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(KEY)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    public String extractSubject(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(KEY)
                .build()
                .parseClaimsJws(token)
                .getBody()
                .getSubject();
    }

    public Boolean validateToken(String token) {
        try {
            Jwts.parserBuilder().setSigningKey(KEY).build().parseClaimsJws(token);
            return true;
        } catch (JwtException | IllegalArgumentException exception) {
            return false;
        }
    }

}


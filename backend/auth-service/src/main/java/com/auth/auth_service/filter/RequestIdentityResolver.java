package com.auth.auth_service.filter;

import com.common.common_module.exception.ForbiddenException;
import com.common.common_module.exception.UnauthorizedException;
import com.common.common_module.utility.Constants;
import com.common.common_module.utility.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class RequestIdentityResolver {

    private final JwtUtil jwtUtil;

    public record Identity(String userId, String email, String role) {}

    public Optional<Identity> resolveOptional(HttpServletRequest request) {
        String headerUserId = request.getHeader(Constants.HEADER_USER_ID);
        String headerRole = request.getHeader(Constants.HEADER_USER_ROLE);
        String headerEmail = request.getHeader(Constants.HEADER_USER_EMAIL);

        if (headerUserId != null && !headerUserId.isBlank()) {
            return Optional.of(new Identity(
                    headerUserId,
                    headerEmail != null ? headerEmail : "",
                    headerRole != null && !headerRole.isBlank() ? headerRole : "USER"
            ));
        }

        // Direct-service call fallback using JWT cookie
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if (Constants.ACCESS_TOKEN.equals(cookie.getName()) && jwtUtil.validateToken(cookie.getValue())) {
                    Claims claims = jwtUtil.extractClaims(cookie.getValue());
                    Object uid = claims.get(Constants.USER_ID);
                    Object role = claims.get(Constants.ROLE);
                    if (uid != null) {
                        return Optional.of(new Identity(
                                uid.toString(),
                                claims.getSubject(),
                                role != null ? role.toString() : "USER"
                        ));
                    }
                }
            }
        }
        return Optional.empty();
    }

    public Identity requireAuthenticated(HttpServletRequest request) {
        return resolveOptional(request)
                .orElseThrow(() -> new UnauthorizedException("Authentication required"));
    }

    public Identity requireAdmin(HttpServletRequest request) {
        Identity identity = requireAuthenticated(request);
        if (!"ADMIN".equalsIgnoreCase(identity.role())) {
            throw new ForbiddenException("Admin privileges required");
        }
        return identity;
    }
}

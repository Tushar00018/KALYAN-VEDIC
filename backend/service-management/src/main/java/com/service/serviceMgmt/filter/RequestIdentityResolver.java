package com.service.serviceMgmt.filter;

import com.common.common_module.exception.ForbiddenException;
import com.common.common_module.exception.UnauthorizedException;
import com.common.common_module.utility.Constants;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@Slf4j
public class RequestIdentityResolver {

    public record Identity(String userId, String email, String role) {}

    public Optional<Identity> resolveOptional(HttpServletRequest request) {
        String userId = request.getHeader(Constants.HEADER_USER_ID);
        log.info("This is an USERiD: {}: ", userId);
        if (userId == null || userId.isBlank()) {
            return Optional.empty();
        }
        String email = request.getHeader(Constants.HEADER_USER_EMAIL);
        String role = request.getHeader(Constants.HEADER_USER_ROLE);
        return Optional.of(new Identity(
                userId,
                email != null ? email : "",
                role != null && !role.isBlank() ? role : "USER"
        ));
    }

    public Identity requireAuthenticated(HttpServletRequest request) {
        return resolveOptional(request)
                .orElseThrow(() -> new UnauthorizedException("Authentication required"));
    }

    public Identity requireProviderOrAdmin(HttpServletRequest request) {
        Identity identity = requireAuthenticated(request);
        if (!"PROVIDER".equalsIgnoreCase(identity.role()) && !"ADMIN".equalsIgnoreCase(identity.role())) {
            throw new ForbiddenException("Provider or Admin privileges required");
        }
        return identity;
    }

    public Identity requireAdmin(HttpServletRequest request) {
        Identity identity = requireAuthenticated(request);
        if (!"ADMIN".equalsIgnoreCase(identity.role())) {
            throw new ForbiddenException("Admin privileges required");
        }
        return identity;
    }
}

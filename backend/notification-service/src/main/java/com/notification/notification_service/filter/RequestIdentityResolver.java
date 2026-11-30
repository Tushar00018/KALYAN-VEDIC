package com.notification.notification_service.filter;

import com.common.common_module.exception.UnauthorizedException;
import com.common.common_module.utility.Constants;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

@Component
public class RequestIdentityResolver {

    public record Identity(String userId, String email, String role) {}

    public Identity requireAuthenticated(HttpServletRequest request) {
        String userId = request.getHeader(Constants.HEADER_USER_ID);
        if (userId == null || userId.isBlank()) {
            throw new UnauthorizedException("Authentication required");
        }
        String email = request.getHeader(Constants.HEADER_USER_EMAIL);
        String role = request.getHeader(Constants.HEADER_USER_ROLE);
        return new Identity(
                userId,
                email != null ? email : "",
                role != null && !role.isBlank() ? role : "USER"
        );
    }
}

package com.auth.auth_service.controller;

import com.auth.auth_service.dao.LoginUser;
import com.auth.auth_service.dao.ResetPassword;
import com.auth.auth_service.dto.ChangePasswordRequest;
import com.auth.auth_service.dto.RegisterRequest;
import com.auth.auth_service.dto.UpdateProfileRequest;
import com.auth.auth_service.dto.UserResponse;
import com.auth.auth_service.dto.UserStatusUpdateRequest;
import com.auth.auth_service.filter.RequestIdentityResolver;
import com.auth.auth_service.service.AuthService;
import com.common.common_module.model.UserDto;
import com.common.common_module.resilience.CircuitBreakerExecutor;
import com.common.common_module.response.ApiResponse;
import com.common.common_module.response.PagedResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/session")
@Tag(name = "Authentication & Users", description = "Session management, registration, profile, and admin user controls")
public class AuthController {

    private final AuthService authService;
    private final RequestIdentityResolver identityResolver;
    private final CircuitBreakerExecutor circuitBreakerExecutor;

    @Operation(summary = "List users (Admin only)")
    @GetMapping("/user")
    public ResponseEntity<ApiResponse<PagedResponse<UserResponse>>> getUsers(
            HttpServletRequest request,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        identityResolver.requireAdmin(request);
        return authService.listUsers(page, size);
    }

    @Operation(summary = "Authenticate user and set HttpOnly session cookies")
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<UserDto>> login(@Valid @RequestBody LoginUser loginUser) {
        return circuitBreakerExecutor.execute(
                "authLogin",
                () -> authService.login(loginUser),
                ex -> ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(ApiResponse.<UserDto>builder()
                        .success(false)
                        .message("Authentication service is temporarily unavailable. Please try again shortly.")
                        .build())
        );
    }

    @Operation(summary = "Register a new USER or PROVIDER account")
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserResponse>> register(@Valid @RequestBody RegisterRequest registerRequest) {
        return authService.register(registerRequest);
    }

    @Operation(summary = "Logout and clear auth cookies")
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(HttpServletRequest request) {
        return authService.logout(request);
    }

    @Operation(summary = "Get current authenticated user profile")
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> getCurrentProfile(HttpServletRequest request) {
        var identity = identityResolver.requireAuthenticated(request);
        return authService.getProfile(identity.userId());
    }

    @Operation(summary = "Update current authenticated user profile")
    @PatchMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> updateCurrentProfile(
            HttpServletRequest request,
            @Valid @RequestBody UpdateProfileRequest updateRequest) {
        var identity = identityResolver.requireAuthenticated(request);
        return authService.updateProfile(identity.userId(), updateRequest);
    }

    @Operation(summary = "Change password for current authenticated user")
    @PatchMapping("/change-password")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            HttpServletRequest request,
            @Valid @RequestBody ChangePasswordRequest changePasswordRequest) {
        var identity = identityResolver.requireAuthenticated(request);
        return authService.changePassword(identity.userId(), changePasswordRequest);
    }

    @Operation(summary = "Reset password verifying old password")
    @PatchMapping("/reset-password")
    public ResponseEntity<ApiResponse<UserResponse>> updatePassword(
            HttpServletRequest request,
            @Valid @RequestBody ResetPassword resetPassword) {
        var identityOpt = identityResolver.resolveOptional(request);
        return authService.resetPassword(
                resetPassword,
                identityOpt.map(RequestIdentityResolver.Identity::userId).orElse(null),
                identityOpt.map(RequestIdentityResolver.Identity::role).orElse(null)
        );
    }

    @Operation(summary = "Update user account status (Admin only)")
    @PatchMapping("/admin/users/{userId}/status")
    public ResponseEntity<ApiResponse<UserResponse>> updateUserStatus(
            HttpServletRequest request,
            @PathVariable String userId,
            @Valid @RequestBody UserStatusUpdateRequest statusUpdateRequest) {
        var admin = identityResolver.requireAdmin(request);
        return authService.updateUserStatus(userId, admin.userId(), statusUpdateRequest);
    }
}

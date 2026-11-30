package com.auth.auth_service.service;

import com.auth.auth_service.dao.LoginUser;
import com.auth.auth_service.dao.ResetPassword;
import com.auth.auth_service.dto.ChangePasswordRequest;
import com.auth.auth_service.dto.RegisterRequest;
import com.auth.auth_service.dto.UpdateProfileRequest;
import com.auth.auth_service.dto.UserResponse;
import com.auth.auth_service.dto.UserStatusUpdateRequest;
import com.auth.auth_service.enums.UserStatus;
import com.auth.auth_service.enums.UserType;
import com.auth.auth_service.model.User;
import com.auth.auth_service.repository.UserRepo;
import com.common.common_module.exception.BusinessException;
import com.common.common_module.exception.ConflictException;
import com.common.common_module.exception.ForbiddenException;
import com.common.common_module.exception.ResourceNotFoundException;
import com.common.common_module.exception.UnauthorizedException;
import com.common.common_module.model.UserDto;
import com.common.common_module.response.ApiResponse;
import com.common.common_module.response.PagedResponse;
import com.common.common_module.utility.Constants;
import com.common.common_module.utility.JwtUtil;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    @Value("${EXPIRATION_TIME:180000}")
    private long expirationTimeMs;
    @Value("${REFRESH_TOKEN_EXPIRATION_TIME:604800000}")
    private long refreshTokenExpirationTimeMs;
    @Value("${app.cookie.secure:false}")
    private boolean cookieSecure;
    @Value("${app.cookie.same-site:Lax}")
    private String cookieSameSite;

    private final JwtUtil jwt;
    private final UserRepo userRepo;
    private final ModelMapper modelMapper;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public ResponseEntity<ApiResponse<UserDto>> login(LoginUser loginUser) {
        String normalizedEmail = loginUser.getEmail().trim().toLowerCase();
        User user = userRepo.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("LOGIN_FAILED", "Invalid email or password"));

        if (!passwordEncoder.matches(loginUser.getPassword(), user.getPassword())) {
            throw new UnauthorizedException("LOGIN_FAILED", "Invalid email or password");
        }

        UserDto userDto = modelMapper.map(user, UserDto.class);

        if (user.getStatus() != UserStatus.ACTIVE) {
            log.warn("Login attempt for non-active user email={}, status={}", user.getEmail(), user.getStatus());
            ApiResponse<UserDto> blockedResponse = ApiResponse.<UserDto>builder()
                    .success(Boolean.TRUE)
                    .message("Account status: " + user.getStatus())
                    .data(userDto)
                    .build();
            return ResponseEntity.ok(blockedResponse);
        }

        String token = jwt.generateToken(userDto, false);
        String refreshToken = jwt.generateToken(userDto, true);

        ResponseCookie accessCookie = buildCookie(Constants.ACCESS_TOKEN, token, Math.max(1, expirationTimeMs / 1000));
        ResponseCookie refreshCookie = buildCookie(Constants.REFRESH_TOKEN, refreshToken, Math.max(1, refreshTokenExpirationTimeMs / 1000));

        ApiResponse<UserDto> response = ApiResponse.<UserDto>builder()
                .success(Boolean.TRUE)
                .message("Logged-in successfully")
                .data(userDto)
                .build();
        log.info("User logged in successfully: userId={}", user.getId());
        return ResponseEntity.status(HttpStatus.OK)
                .header(HttpHeaders.SET_COOKIE, accessCookie.toString())
                .header(HttpHeaders.SET_COOKIE, refreshCookie.toString())
                .body(response);
    }

    public ResponseEntity<ApiResponse<UserResponse>> register(RegisterRequest request) {
        if (request.getType() == UserType.ADMIN) {
            throw new ForbiddenException("ROLE_NOT_ALLOWED", "Admin registration is not permitted");
        }

        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userRepo.findByEmail(normalizedEmail).isPresent()) {
            throw new ConflictException("EMAIL_EXISTS", "Email already exists");
        }
        if (userRepo.findByMobile(request.getMobile().trim()).isPresent()) {
            throw new ConflictException("MOBILE_EXISTS", "Mobile number already exists");
        }

        User user = new User();
        user.setFirstName(request.getFirstName().trim());
        user.setLastName(request.getLastName().trim());
        user.setEmail(normalizedEmail);
        user.setMobile(request.getMobile().trim());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setType(request.getType() != null ? request.getType() : UserType.USER);
        user.setStatus(UserStatus.ACTIVE);
        user.setAddress(request.getAddress());
        user.setIsEmailVerified(Boolean.FALSE);
        user.setIsMobileVerified(Boolean.FALSE);

        User registeredUser = userRepo.save(user);
        UserResponse userResponse = UserResponse.fromEntity(registeredUser);

        ApiResponse<UserResponse> response = ApiResponse.<UserResponse>builder()
                .success(Boolean.TRUE)
                .message("Registered Successfully")
                .data(userResponse)
                .build();
        log.info("Registered new user: userId={}, type={}", registeredUser.getId(), registeredUser.getType());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    public ResponseEntity<ApiResponse<UserResponse>> getProfile(String userId) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(Constants.USER_NOT_FOUND, "User not found"));
        return ResponseEntity.ok(ApiResponse.<UserResponse>builder()
                .success(Boolean.TRUE)
                .message("Profile fetched successfully")
                .data(UserResponse.fromEntity(user))
                .build());
    }

    public ResponseEntity<ApiResponse<UserResponse>> updateProfile(String userId, UpdateProfileRequest request) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(Constants.USER_NOT_FOUND, "User not found"));

        if (request.getFirstName() != null && !request.getFirstName().isBlank()) {
            user.setFirstName(request.getFirstName().trim());
        }
        if (request.getLastName() != null && !request.getLastName().isBlank()) {
            user.setLastName(request.getLastName().trim());
        }
        if (request.getMobile() != null && !request.getMobile().isBlank()) {
            String trimmedMobile = request.getMobile().trim();
            userRepo.findByMobile(trimmedMobile).ifPresent(existing -> {
                if (!existing.getId().equals(userId)) {
                    throw new ConflictException("MOBILE_EXISTS", "Mobile number already exists");
                }
            });
            user.setMobile(trimmedMobile);
        }
        if (request.getAddress() != null) {
            user.setAddress(request.getAddress().trim());
        }
        if (request.getProfile() != null) {
            user.setProfile(request.getProfile().trim());
        }

        User updated = userRepo.save(user);
        return ResponseEntity.ok(ApiResponse.<UserResponse>builder()
                .success(Boolean.TRUE)
                .message("Profile updated successfully")
                .data(UserResponse.fromEntity(updated))
                .build());
    }

    public ResponseEntity<ApiResponse<Void>> changePassword(String userId, ChangePasswordRequest request) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(Constants.USER_NOT_FOUND, "User not found"));
        updatePasswordInternal(user, request.getOldPassword(), request.getNewPassword());
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .success(Boolean.TRUE)
                .message("Password updated successfully")
                .build());
    }

    public ResponseEntity<ApiResponse<UserResponse>> resetPassword(ResetPassword resetPassword, String authenticatedUserId, String authenticatedRole) {
        User user = null;
        String email = resetPassword.getEmail();
        String mobile = resetPassword.getMobile();
        if (email != null && !email.isBlank()) {
            user = userRepo.findByEmail(email.trim().toLowerCase())
                    .orElseThrow(() -> new ResourceNotFoundException(Constants.USER_NOT_FOUND, "User not found for Email: " + email));
        } else if (mobile != null && !mobile.isBlank()) {
            user = userRepo.findByMobile(mobile.trim())
                    .orElseThrow(() -> new ResourceNotFoundException(Constants.USER_NOT_FOUND, "User not found for Mobile: " + mobile));
        }

        if (user == null) {
            throw new BusinessException(Constants.INVALID_DATA, "Invalid Email or Mobile number");
        }

        if (authenticatedUserId != null && !authenticatedUserId.equals(user.getId()) && !"ADMIN".equalsIgnoreCase(authenticatedRole)) {
            throw new ForbiddenException("Cannot reset password for another account");
        }

        updatePasswordInternal(user, resetPassword.getOldPassword(), resetPassword.getNewPassword());

        return ResponseEntity.ok(ApiResponse.<UserResponse>builder()
                .success(Boolean.TRUE)
                .message("Password updated successfully")
                .data(UserResponse.fromEntity(user))
                .build());
    }

    private void updatePasswordInternal(User user, String oldPassword, String newPassword) {
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new BusinessException(Constants.INVALID_DATA, "Old password doesn't match");
        }
        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            throw new BusinessException(Constants.INVALID_DATA, "This password is already in use. Please create a new password.");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepo.save(user);
    }

    public ResponseEntity<ApiResponse<Void>> logout(HttpServletRequest request) {
        String email = "anonymous";
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if (Constants.ACCESS_TOKEN.equalsIgnoreCase(cookie.getName())) {
                    email = jwt.parseClaimsAllowExpired(cookie.getValue())
                            .map(c -> c.getSubject())
                            .orElse("unknown");
                }
            }
        }

        ResponseCookie clearAccess = buildCookie(Constants.ACCESS_TOKEN, "", 0);
        ResponseCookie clearRefresh = buildCookie(Constants.REFRESH_TOKEN, "", 0);

        log.info("User logged out: email={}", email);
        ApiResponse<Void> response = ApiResponse.<Void>builder()
                .success(Boolean.TRUE)
                .message("Logged out User successfully")
                .build();
        return ResponseEntity.status(HttpStatus.OK)
                .header(HttpHeaders.SET_COOKIE, clearAccess.toString())
                .header(HttpHeaders.SET_COOKIE, clearRefresh.toString())
                .body(response);
    }

    public ResponseEntity<ApiResponse<PagedResponse<UserResponse>>> listUsers(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);
        Page<User> userPage = userRepo.findAll(PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt")));
        List<UserResponse> users = userPage.getContent().stream()
                .map(UserResponse::fromEntity)
                .toList();

        PagedResponse<UserResponse> paged = PagedResponse.<UserResponse>builder()
                .content(users)
                .page(userPage.getNumber())
                .size(userPage.getSize())
                .totalElements(userPage.getTotalElements())
                .totalPages(userPage.getTotalPages())
                .first(userPage.isFirst())
                .last(userPage.isLast())
                .build();

        return ResponseEntity.ok(ApiResponse.<PagedResponse<UserResponse>>builder()
                .success(Boolean.TRUE)
                .message("Users fetched successfully")
                .data(paged)
                .build());
    }

    public ResponseEntity<ApiResponse<UserResponse>> updateUserStatus(String targetUserId, String adminUserId, UserStatusUpdateRequest request) {
        if (targetUserId.equals(adminUserId) && request.getStatus() != UserStatus.ACTIVE) {
            throw new BusinessException("SELF_MODIFICATION_DENIED", "Administrators cannot block or delete their own account");
        }
        User user = userRepo.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException(Constants.USER_NOT_FOUND, "User not found"));
        user.setStatus(request.getStatus());
        User saved = userRepo.save(user);
        return ResponseEntity.ok(ApiResponse.<UserResponse>builder()
                .success(Boolean.TRUE)
                .message("User status updated successfully")
                .data(UserResponse.fromEntity(saved))
                .build());
    }

    private ResponseCookie buildCookie(String name, String value, long maxAgeSeconds) {
        return ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(cookieSecure)
                .path("/")
                .sameSite(cookieSameSite)
                .maxAge(maxAgeSeconds)
                .build();
    }
}

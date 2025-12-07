package com.auth.auth_service.service;

import com.auth.auth_service.dao.LoginUser;
import com.auth.auth_service.exception.BusinessException;
import com.auth.auth_service.model.User;
import com.auth.auth_service.repository.UserRepo;
import com.auth.auth_service.response.ApiResponse;
import com.auth.auth_service.utility.Jwt;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LoginService {

    private final Jwt jwt;
    private final UserRepo userRepo;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public ResponseEntity<ApiResponse<Void>> login(LoginUser loginUser) {
        User user = userRepo.findByEmail(loginUser.getEmail())
                .orElseThrow(() -> new BusinessException("USER_NOT_FOUND", "Invalid email"));

        if (!passwordEncoder.matches(loginUser.getPassword(), user.getPassword())) {
            throw new BusinessException("LOGIN_FAILED", "Invalid email or password");
        }

        String token = jwt.generateToken(user, Boolean.FALSE);
        String refreshToken = jwt.generateToken(user, Boolean.TRUE);
        ResponseCookie responseCookie = ResponseCookie.from("access_token", token)
                .httpOnly(Boolean.TRUE)
                .secure(Boolean.TRUE)
                .path("/")
                .sameSite("None")
                .maxAge(60 * 10)
                .build();

        ResponseCookie responseRefreshToken = ResponseCookie.from("refresh_token", refreshToken)
                .httpOnly(Boolean.TRUE)
                .secure(Boolean.TRUE)
                .path("/auth/refresh")
                .sameSite("None")
                .maxAge(60L * 60 * 24 * 7)
                .build();

        ApiResponse<Void> response = ApiResponse.<Void>builder()
                .success(Boolean.TRUE)
                .message("Logged-in successfully")
                .build();

        return ResponseEntity.status(HttpStatus.OK)
                .header(HttpHeaders.SET_COOKIE, responseCookie.toString())
                .header(HttpHeaders.SET_COOKIE, responseRefreshToken.toString())
                .body(response);
    }
}

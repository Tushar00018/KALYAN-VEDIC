package com.auth.auth_service.service;

import com.auth.auth_service.dao.LoginUser;
import com.auth.auth_service.exception.BusinessException;
import com.auth.auth_service.model.User;
import com.auth.auth_service.repository.UserRepo;
import com.common.common_module.model.UserDto;
import com.common.common_module.response.ApiResponse;
import com.common.common_module.utility.Constants;
import com.common.common_module.utility.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LoginService {

    @Value("${EXPIRATION_TIME}")
    private long EXPIRATION_TIME;
    @Value("${REFRESH_TOKEN_EXPIRATION_TIME}")
    private long REFRESH_TOKEN_EXPIRATION_TIME;
    private final JwtUtil jwt;
    private final UserRepo userRepo;
    private final ModelMapper modelMapper;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public ResponseEntity<ApiResponse<Void>> login(LoginUser loginUser) {
        User user = userRepo.findByEmail(loginUser.getEmail())
                .orElseThrow(() -> new BusinessException("USER_NOT_FOUND", "Invalid email"));

        if (!passwordEncoder.matches(loginUser.getPassword(), user.getPassword())) {
            throw new BusinessException("LOGIN_FAILED", "Invalid email or password");
        }

        UserDto userDto = modelMapper.map(user, UserDto.class);
        String token = jwt.generateToken(userDto, Boolean.FALSE);
        String refreshToken = jwt.generateToken(userDto, Boolean.TRUE);
        ResponseCookie responseCookie = ResponseCookie.from(Constants.ACCESS_TOKEN, token)
                .httpOnly(Boolean.TRUE)
                .secure(Boolean.TRUE)
                .path("/")
                .sameSite("None")
                .maxAge(EXPIRATION_TIME/1000)
                .build();

        ResponseCookie responseRefreshToken = ResponseCookie.from(Constants.REFRESH_TOKEN, refreshToken)
                .httpOnly(Boolean.TRUE)
                .secure(Boolean.TRUE)
                .path("/")
                .sameSite("None")
                .maxAge(REFRESH_TOKEN_EXPIRATION_TIME/1000)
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

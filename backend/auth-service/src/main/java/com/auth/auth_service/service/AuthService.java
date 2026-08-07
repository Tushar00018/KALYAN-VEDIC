package com.auth.auth_service.service;

import com.auth.auth_service.dao.LoginUser;
import com.auth.auth_service.dao.ResetPassword;
import com.auth.auth_service.model.User;
import com.auth.auth_service.repository.UserRepo;
import com.common.common_module.exception.BusinessException;
import com.common.common_module.model.UserDto;
import com.common.common_module.response.ApiResponse;
import com.common.common_module.utility.Constants;
import com.common.common_module.utility.JwtUtil;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
@Slf4j
public class AuthService {

    @Value("${EXPIRATION_TIME}")
    private long EXPIRATION_TIME;
    @Value("${REFRESH_TOKEN_EXPIRATION_TIME}")
    private long REFRESH_TOKEN_EXPIRATION_TIME;
    private final JwtUtil jwt;
    private final UserRepo userRepo;
    private final ModelMapper modelMapper;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public ResponseEntity<ApiResponse<UserDto>> login(LoginUser loginUser) {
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

        ApiResponse<UserDto> response = ApiResponse.<UserDto>builder()
                .success(Boolean.TRUE)
                .message("Logged-in successfully")
                .data(userDto)
                .build();
        log.info("{} : Logged-In Successfully", user.getEmail());
        return ResponseEntity.status(HttpStatus.OK)
                .header(HttpHeaders.SET_COOKIE, responseCookie.toString())
                .header(HttpHeaders.SET_COOKIE, responseRefreshToken.toString())
                .body(response);
    }

    public ResponseEntity<ApiResponse<User>> register(User user) {
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        User registeredUser = userRepo.save(user);
        registeredUser.setPassword(null);
        ApiResponse<User> response = ApiResponse.<User>builder()
                .success(Boolean.TRUE)
                .message("Registered Successfully")
                .data(registeredUser)
                .build();
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    public ResponseEntity<ApiResponse<User>> resetPassword(ResetPassword resetPassword) {
        User user = null;
        String email = resetPassword.getEmail();
        String mobile = resetPassword.getMobile();
        if (email != null && !email.isBlank()) {
            user = userRepo.findByEmail(email).orElseThrow(() -> new BusinessException(Constants.USER_NOT_FOUND, "User not found for Email: " + email));
        } else if (mobile != null && !mobile.isBlank()) {
            user = userRepo.findByMobile(mobile).orElseThrow(() -> new BusinessException(Constants.USER_NOT_FOUND, "User not found for Mobile: " + mobile));
        }

        if (user == null) {
            throw new BusinessException(Constants.INVALID_DATA, "Invalid Email or Mobile number");
        }

        if (!passwordEncoder.matches(resetPassword.getOldPassword(), user.getPassword())) {
            throw new BusinessException(Constants.INVALID_DATA, "Old password doesn't match");
        }

        if (passwordEncoder.matches(resetPassword.getNewPassword(), user.getPassword())) {
            throw new BusinessException(Constants.INVALID_DATA, "This password is already in use. Please create a new password.");
        }
        String newEncodedPass = passwordEncoder.encode(resetPassword.getNewPassword());
        user.setPassword(newEncodedPass);
        userRepo.save(user);

        ApiResponse<User> response = ApiResponse.<User>builder()
                .success(Boolean.TRUE)
                .message("Password updated successfully")
                .build();

        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    public ResponseEntity<ApiResponse<Void>> logout(HttpServletRequest request) {

        String email = "";
        Cookie[] accessToken = request.getCookies();
        for(Cookie cookie : accessToken) {
            if(cookie.getName().equalsIgnoreCase(Constants.ACCESS_TOKEN)) {
                email = jwt.extractSubject(cookie.getValue());
            }
        }

        ResponseCookie accessCookies = ResponseCookie.from(Constants.ACCESS_TOKEN, "")
                .httpOnly(Boolean.TRUE)
                .secure(Boolean.TRUE)
                .path("/")
                .maxAge(0)
                .sameSite("None")
                .build();

        ResponseCookie refreshCookie = ResponseCookie.from(Constants.REFRESH_TOKEN, "")
                .httpOnly(Boolean.TRUE)
                .secure(Boolean.TRUE)
                .path("/")
                .sameSite("None")
                .maxAge(0)
                .build();
        log.info("{}: Logged-out successfully", email);
        ApiResponse<Void> response = ApiResponse.<Void>
                builder()
                .success(Boolean.TRUE)
                .message("Logged out User successfully")
                .build();
        return ResponseEntity.status(HttpStatus.OK)
                .header(HttpHeaders.SET_COOKIE, accessCookies.toString())
                .header(HttpHeaders.SET_COOKIE, refreshCookie.toString())
                .body(response);
    }
}

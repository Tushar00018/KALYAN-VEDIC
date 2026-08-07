package com.auth.auth_service.controller;

import com.auth.auth_service.dao.LoginUser;
import com.auth.auth_service.dao.ResetPassword;
import com.auth.auth_service.service.AuthService;
import com.common.common_module.model.UserDto;
import com.common.common_module.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import com.auth.auth_service.model.User;
import com.auth.auth_service.repository.UserRepo;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/session")
public class AuthController {

    private final UserRepo userRepo;
    private final AuthService authService;

    @GetMapping("/user")
    public List<User> getUser() {
        return userRepo.findAll();
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<UserDto>> login(@Valid @RequestBody LoginUser loginUser) {
        return authService.login(loginUser);
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<User>> register(@Valid @RequestBody User user) {
        return authService.register(user) ;
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(HttpServletRequest request) {
        return authService.logout(request) ;
    }

    @PatchMapping("/reset-password")
    public ResponseEntity<ApiResponse<User>> updatePassword(@Valid @RequestBody ResetPassword resetPassword) {
        return authService.resetPassword(resetPassword);
    }
}

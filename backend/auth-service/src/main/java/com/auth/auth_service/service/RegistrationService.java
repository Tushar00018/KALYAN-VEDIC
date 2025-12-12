package com.auth.auth_service.service;

import com.auth.auth_service.model.User;
import com.auth.auth_service.repository.UserRepo;
import com.common.common_module.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RegistrationService {

    private final UserRepo userRepo;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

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
}

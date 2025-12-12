package com.auth.auth_service.controller;

import com.auth.auth_service.dao.LoginUser;
import com.auth.auth_service.service.LoginService;
import com.common.common_module.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/login")
@RequiredArgsConstructor
public class LoginController {

    private final LoginService loginService;

    @PostMapping
    public ResponseEntity<ApiResponse<Void>> login(@Valid @RequestBody LoginUser loginUser) {

        return loginService.login(loginUser);
    }
}

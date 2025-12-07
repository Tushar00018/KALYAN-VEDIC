package com.auth.auth_service.controller;

import lombok.RequiredArgsConstructor;
import com.auth.auth_service.model.User;
import com.auth.auth_service.repository.UserRepo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/user")
public class AuthController {

    private final UserRepo userRepo;

    @GetMapping
    public List<User> getUser() {
        return userRepo.findAll();
    }
}

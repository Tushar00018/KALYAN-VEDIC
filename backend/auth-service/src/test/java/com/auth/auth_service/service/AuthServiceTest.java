package com.auth.auth_service.service;

import com.auth.auth_service.dao.LoginUser;
import com.auth.auth_service.dto.RegisterRequest;
import com.auth.auth_service.dto.UpdateProfileRequest;
import com.auth.auth_service.enums.UserStatus;
import com.auth.auth_service.enums.UserType;
import com.auth.auth_service.model.User;
import com.auth.auth_service.repository.UserRepo;
import com.common.common_module.exception.ConflictException;
import com.common.common_module.exception.ForbiddenException;
import com.common.common_module.exception.UnauthorizedException;
import com.common.common_module.utility.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepo userRepo;

    private AuthService authService;
    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil("mySuperSecretKeyForJwt1092387456", 180_000L, 604_800_000L);
        authService = new AuthService(jwtUtil, userRepo, new ModelMapper());
        ReflectionTestUtils.setField(authService, "expirationTimeMs", 180_000L);
        ReflectionTestUtils.setField(authService, "refreshTokenExpirationTimeMs", 604_800_000L);
        ReflectionTestUtils.setField(authService, "cookieSecure", false);
        ReflectionTestUtils.setField(authService, "cookieSameSite", "Lax");
    }

    @Test
    void registerShouldRejectAdminRole() {
        RegisterRequest req = RegisterRequest.builder()
                .firstName("Admin")
                .lastName("Attacker")
                .email("attacker@example.com")
                .mobile("9876543210")
                .password("Password@123")
                .type(UserType.ADMIN)
                .build();

        assertThrows(ForbiddenException.class, () -> authService.register(req));
        verify(userRepo, never()).save(any());
    }

    @Test
    void registerShouldRejectDuplicateEmail() {
        RegisterRequest req = RegisterRequest.builder()
                .firstName("Asha")
                .lastName("Rao")
                .email("asha@example.com")
                .mobile("9876543210")
                .password("Password@123")
                .type(UserType.USER)
                .build();

        when(userRepo.findByEmail("asha@example.com")).thenReturn(Optional.of(new User()));

        assertThrows(ConflictException.class, () -> authService.register(req));
    }

    @Test
    void loginShouldSetCookiesAndReturnUserDtoForValidCredentials() {
        User user = new User();
        user.setId("user-1");
        user.setFirstName("Asha");
        user.setLastName("Rao");
        user.setEmail("asha@example.com");
        user.setMobile("9876543210");
        user.setPassword(new BCryptPasswordEncoder().encode("Password@123"));
        user.setType(UserType.USER);
        user.setStatus(UserStatus.ACTIVE);

        when(userRepo.findByEmail("asha@example.com")).thenReturn(Optional.of(user));

        LoginUser loginUser = new LoginUser();
        loginUser.setEmail("ASHA@example.com");
        loginUser.setPassword("Password@123");

        var response = authService.login(loginUser);
        assertEquals(200, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().getSuccess());
        assertEquals("user-1", response.getBody().getData().getId());
        assertEquals(2, response.getHeaders().get("Set-Cookie").size());
    }

    @Test
    void loginShouldThrowUnauthorizedOnBadPassword() {
        User user = new User();
        user.setEmail("asha@example.com");
        user.setPassword(new BCryptPasswordEncoder().encode("Password@123"));
        when(userRepo.findByEmail("asha@example.com")).thenReturn(Optional.of(user));

        LoginUser loginUser = new LoginUser();
        loginUser.setEmail("asha@example.com");
        loginUser.setPassword("WrongPass1");

        assertThrows(UnauthorizedException.class, () -> authService.login(loginUser));
    }

    @Test
    void logoutShouldHandleNullCookiesSafely() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        var response = authService.logout(request);
        assertEquals(200, response.getStatusCode().value());
        assertEquals(2, response.getHeaders().get("Set-Cookie").size());
    }

    @Test
    void updateProfileShouldOnlyUpdateAllowedFields() {
        User existing = new User();
        existing.setId("u-1");
        existing.setFirstName("Old");
        existing.setLastName("Name");
        existing.setEmail("u1@example.com");
        existing.setMobile("9876543210");
        existing.setType(UserType.USER);
        existing.setStatus(UserStatus.ACTIVE);

        when(userRepo.findById("u-1")).thenReturn(Optional.of(existing));
        when(userRepo.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateProfileRequest req = UpdateProfileRequest.builder()
                .firstName("NewFirst")
                .address("Bengaluru")
                .build();

        var res = authService.updateProfile("u-1", req);
        assertEquals("NewFirst", res.getBody().getData().getFirstName());
        assertEquals("Bengaluru", res.getBody().getData().getAddress());
        assertEquals(UserType.USER, res.getBody().getData().getType());
    }
}

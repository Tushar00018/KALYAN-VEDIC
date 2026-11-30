package com.auth.auth_service.controller;

import com.auth.auth_service.dto.RegisterRequest;
import com.auth.auth_service.dto.UserResponse;
import com.auth.auth_service.enums.UserStatus;
import com.auth.auth_service.enums.UserType;
import com.auth.auth_service.exceptions.GlobalExceptionHandler;
import com.auth.auth_service.filter.RequestIdentityResolver;
import com.auth.auth_service.service.AuthService;
import com.common.common_module.exception.ForbiddenException;
import com.common.common_module.exception.UnauthorizedException;
import com.common.common_module.response.ApiResponse;
import com.common.common_module.utility.Constants;
import com.common.common_module.utility.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AuthController.class, properties = {
        "spring.cloud.bootstrap.enabled=false",
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.mongo.MongoAutoConfiguration,org.springframework.boot.autoconfigure.data.mongo.MongoDataAutoConfiguration"
})
@Import(GlobalExceptionHandler.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private RequestIdentityResolver identityResolver;

    @MockitoBean
    private JwtUtil jwtUtil;

    @Test
    void registerShouldReturn201WithSanitizedUserResponse() throws Exception {
        RegisterRequest req = RegisterRequest.builder()
                .firstName("Kavya")
                .lastName("Nair")
                .email("kavya@example.com")
                .mobile("9876543210")
                .password("SecurePass@123")
                .type(UserType.USER)
                .build();

        UserResponse userResponse = UserResponse.builder()
                .id("u-101")
                .firstName("Kavya")
                .lastName("Nair")
                .email("kavya@example.com")
                .type(UserType.USER)
                .status(UserStatus.ACTIVE)
                .build();

        when(authService.register(any(RegisterRequest.class))).thenReturn(
                ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.<UserResponse>builder()
                        .success(true)
                        .message("Registered Successfully")
                        .data(userResponse)
                        .build()));

        mockMvc.perform(post("/session/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value("u-101"))
                .andExpect(jsonPath("$.data.password").doesNotExist());
    }

    @Test
    void getUsersShouldReturn403ForNonAdmin() throws Exception {
        when(identityResolver.requireAdmin(any())).thenThrow(new ForbiddenException("Admin privileges required"));

        mockMvc.perform(get("/session/user")
                        .header(Constants.HEADER_USER_ID, "u-1")
                        .header(Constants.HEADER_USER_ROLE, "USER"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
    }

    @Test
    void getProfileShouldReturn401WhenUnauthenticated() throws Exception {
        when(identityResolver.requireAuthenticated(any())).thenThrow(new UnauthorizedException("Authentication required"));

        mockMvc.perform(get("/session/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }
}

package com.auth.auth_service.dto;

import com.auth.auth_service.enums.UserStatus;
import com.auth.auth_service.enums.UserType;
import com.auth.auth_service.model.User;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {
    private String id;
    private String firstName;
    private String lastName;
    private String email;
    private String mobile;
    private Boolean isMobileVerified;
    private Boolean isEmailVerified;
    private UserType type;
    private UserStatus status;
    private String profile;
    private String address;
    private Instant createdAt;

    public static UserResponse fromEntity(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .mobile(user.getMobile())
                .isMobileVerified(user.getIsMobileVerified())
                .isEmailVerified(user.getIsEmailVerified())
                .type(user.getType())
                .status(user.getStatus())
                .profile(user.getProfile())
                .address(user.getAddress())
                .createdAt(user.getCreatedAt())
                .build();
    }
}

package com.auth.auth_service.dao;

import com.auth.auth_service.annotations.emailOrMobileValidator.EmailOrMobileRequired;
import jakarta.validation.constraints.*;
import lombok.Data;

@Data
@EmailOrMobileRequired
public class ResetPassword {
    @Email(message = "Email must be valid")
    private String email;

    @Pattern(
            regexp = "^[0-9]{10}$",
            message = "Mobile number must be 10 digits"
    )
    private String mobile;

    @NotBlank(message = "Old password is required")
    @Size(min = 8, message = "Old password must be at least 8 characters")
    private String oldPassword;

    @NotBlank(message = "New password is required")
    @Size(min = 8, message = "New password must be at least 8 characters")
    private String newPassword;
}

package com.auth.auth_service.annotations.emailOrMobileValidator;

import com.auth.auth_service.dao.ResetPassword;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class EmailOrMobileValidator implements ConstraintValidator<EmailOrMobileRequired, ResetPassword> {

    @Override
    public boolean isValid(ResetPassword resetPassword, ConstraintValidatorContext constraintValidatorContext) {

        boolean hasEmail = resetPassword.getEmail() != null && !resetPassword.getEmail().isBlank();
        boolean hasMobile = resetPassword.getMobile() != null && !resetPassword.getMobile().isBlank();

        if (hasEmail || hasMobile) {
            return true;
        }

        constraintValidatorContext.disableDefaultConstraintViolation();
        constraintValidatorContext
                .buildConstraintViolationWithTemplate("Either email or mobile number must be provided")
                .addConstraintViolation();

        return false;
    }
}

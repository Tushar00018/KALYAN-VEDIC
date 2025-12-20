package com.auth.auth_service.annotations.emailOrMobileValidator;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = EmailOrMobileValidator.class)
public @interface EmailOrMobileRequired {

    String message() default "Email or Mobile number is required";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}

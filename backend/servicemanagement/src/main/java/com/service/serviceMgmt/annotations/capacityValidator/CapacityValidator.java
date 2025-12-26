package com.service.serviceMgmt.annotations.capacityValidator;

import com.service.serviceMgmt.dao.ServiceDAO;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ValidateMaxCapacity.class)
public @interface CapacityValidator {

    String message() default ServiceDAO.CAPACITY_ERROR;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}

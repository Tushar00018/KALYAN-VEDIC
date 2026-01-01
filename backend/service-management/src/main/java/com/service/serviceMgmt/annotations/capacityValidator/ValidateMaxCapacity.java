package com.service.serviceMgmt.annotations.capacityValidator;

import com.service.serviceMgmt.dao.ServiceDAO;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class ValidateMaxCapacity implements ConstraintValidator<CapacityValidator, ServiceDAO> {

    @Override
    public boolean isValid(ServiceDAO serviceDAO, ConstraintValidatorContext context) {

        if (serviceDAO.getMinCapacity() == null || serviceDAO.getMaxCapacity() == null) {
            return Boolean.TRUE;
        }

        if (serviceDAO.getMinCapacity() < serviceDAO.getMaxCapacity()) {
            return Boolean.TRUE;
        }

        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(ServiceDAO.CAPACITY_ERROR)
                .addConstraintViolation();

        return Boolean.FALSE;
    }

}

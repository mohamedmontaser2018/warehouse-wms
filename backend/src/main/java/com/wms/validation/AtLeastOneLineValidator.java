package com.wms.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.Collection;

public class AtLeastOneLineValidator implements ConstraintValidator<AtLeastOneLine, Collection<?>> {

    @Override
    public boolean isValid(Collection<?> value, ConstraintValidatorContext context) {
        return value != null && !value.isEmpty();
    }
}

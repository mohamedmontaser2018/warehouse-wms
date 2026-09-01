package com.wms.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Field-level constraint: a request's "lines" collection must have at least one entry. */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = AtLeastOneLineValidator.class)
public @interface AtLeastOneLine {
    String message() default "at least one line is required";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}

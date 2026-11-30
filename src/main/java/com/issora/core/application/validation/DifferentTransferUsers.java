package com.issora.core.application.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = DifferentTransferUsersValidator.class)
public @interface DifferentTransferUsers {
    String message() default "Sender and receiver must be different users";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}

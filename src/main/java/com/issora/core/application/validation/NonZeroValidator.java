package com.issora.core.application.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.math.BigDecimal;

public final class NonZeroValidator implements ConstraintValidator<NonZero, BigDecimal> {
    @Override
    public boolean isValid(BigDecimal value, ConstraintValidatorContext context) {
        return value == null || value.signum() != 0; // @NotNull reports missing amounts.
    }
}

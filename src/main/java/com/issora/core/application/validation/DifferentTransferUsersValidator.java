package com.issora.core.application.validation;

import com.issora.core.application.model.dto.request.TransferRequestPortDTO;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public final class DifferentTransferUsersValidator implements ConstraintValidator<DifferentTransferUsers, TransferRequestPortDTO> {

    @Override
    public boolean isValid(TransferRequestPortDTO value, ConstraintValidatorContext context) {
        if (value == null || value.userSenderId() == null || value.userReceiverId() == null) {
            return true; // Null components are reported by their own @NotNull constraints.
        }
        if (!value.userSenderId().equals(value.userReceiverId())) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                .addPropertyNode("userReceiverId")
                .addConstraintViolation();
        return false;
    }
}

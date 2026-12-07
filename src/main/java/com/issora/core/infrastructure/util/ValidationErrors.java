package com.issora.core.infrastructure.util;

import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;

import java.util.List;

/** Formats field and object validation errors for response bodies. */
public final class ValidationErrors {

    private ValidationErrors() {
    }

    public static List<String> from(BindingResult binding) {
        return binding.getAllErrors().stream()
                .map(error -> (error instanceof FieldError fieldError
                        ? fieldError.getField() : error.getObjectName()) + ": " + error.getDefaultMessage())
                .toList();
    }
}

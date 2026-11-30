package com.issora.core.application.model.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.util.Set;

public record UserCreateRequestPortDTO(
        @NotBlank String name,
        String lastName,
        String phone,
        @NotBlank @Email String email,
        Boolean emailVerified,
        Set<String> application
) {
}

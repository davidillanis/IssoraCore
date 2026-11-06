package com.issora.core.application.model.dto.request;

import java.util.Set;

public record UserCreateRequestPortDTO(
        String name,
        String lastName,
        String phone,
        String email,
        Boolean emailVerified,
        Set<String> application
) {
}
package com.issora.core.application.model.dto.request;

public record UserUpdateRequestPortDTO(
        String name,
        String lastName,
        String phone,
        Boolean enabled
) {}

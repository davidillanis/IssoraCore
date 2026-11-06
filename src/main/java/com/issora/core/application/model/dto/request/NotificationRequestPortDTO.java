package com.issora.core.application.model.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record NotificationRequestPortDTO(
        @NotBlank(message = "Token is required")
        @NotNull(message = "Token cannot be null")
        String token,
        String title,
        String body
) {
}

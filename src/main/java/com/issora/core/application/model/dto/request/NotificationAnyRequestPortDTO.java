package com.issora.core.application.model.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record NotificationAnyRequestPortDTO(
        @NotEmpty(message = "Token list is required")
        List<@NotBlank String> tokens,
        @NotBlank String title,
        @NotBlank String body
) {
}

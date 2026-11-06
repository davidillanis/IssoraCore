package com.issora.core.application.model.dto.request;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record NotificationAnyRequestPortDTO(
        @NotEmpty(message = "Token list is required")
        List<String> tokens,
        String title,
        String body
) {
}

package com.issora.core.application.model.dto.response;

import java.util.List;

public record NotificationAnyResponsePortDTO(
        int successCount,
        int failureCount,
        List<SendResultDTO> responses
) {
    public record SendResultDTO(
            boolean successful,
            String messageId,
            String errorCode,
            String errorMessage
    ) {
    }
}

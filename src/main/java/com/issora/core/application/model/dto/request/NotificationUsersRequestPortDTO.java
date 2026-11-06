package com.issora.core.application.model.dto.request;

import java.util.List;
import java.util.UUID;

public record NotificationUsersRequestPortDTO(
        List<UUID> userIds,
        String title,
        String body
) {
}

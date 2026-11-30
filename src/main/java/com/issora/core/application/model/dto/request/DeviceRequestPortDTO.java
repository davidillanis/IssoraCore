package com.issora.core.application.model.dto.request;

import com.issora.core.application.model.enums.EOsType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record DeviceRequestPortDTO(
        @NotBlank String deviceId,
        String deviceModel,
        String fcmToken,
        @NotNull EOsType osType
) {
}

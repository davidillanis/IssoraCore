package com.issora.core.application.model.dto.request;

import com.issora.core.application.model.enums.EOsType;

public record DeviceRequestPortDTO(
        String deviceId,
        String deviceModel,
        String fcmToken,
        EOsType osType
) {
}

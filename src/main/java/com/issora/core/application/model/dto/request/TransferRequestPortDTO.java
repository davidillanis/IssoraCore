package com.issora.core.application.model.dto.request;

import java.math.BigDecimal;
import java.util.UUID;

public record TransferRequestPortDTO(
        UUID userSenderId,
        UUID userReceiverId,
        BigDecimal amount,
        String description
) {
}

package com.issora.core.application.model.dto.request;

import java.math.BigDecimal;
import java.util.UUID;

public record WalletAdjustmentRequestPortDTO(
        UUID userId,
        BigDecimal amount,
        String message,
        String idempotencyKey
) {
}

package com.issora.core.application.model.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record WalletTransactionResponsePortDTO(
        UUID id,
        BigDecimal amount,
        BigDecimal balanceBefore,
        BigDecimal balanceAfter,
        String idempotencyKey,
        String description,
        String externalReference,
        String paymentMethod,
        String type,
        String status,
        LocalDateTime createdAt
) {
}

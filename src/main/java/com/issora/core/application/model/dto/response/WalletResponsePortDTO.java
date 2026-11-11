package com.issora.core.application.model.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record WalletResponsePortDTO(
        UUID id,
        BigDecimal balance,
        BigDecimal availableBalance,
        BigDecimal blockedBalance,
        String currency,
        Long version,
        String status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}

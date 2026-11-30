package com.issora.core.application.model.dto.request;

import com.issora.core.application.validation.NonZero;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record WalletAdjustmentRequestPortDTO(
        @NotNull UUID userId,
        @NotNull @NonZero BigDecimal amount,
        String message,
        @NotBlank String idempotencyKey
) {
}

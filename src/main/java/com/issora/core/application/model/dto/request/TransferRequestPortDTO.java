package com.issora.core.application.model.dto.request;

import com.issora.core.application.validation.DifferentTransferUsers;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.UUID;

@DifferentTransferUsers
public record TransferRequestPortDTO(
        @NotNull UUID userSenderId,
        @NotNull UUID userReceiverId,
        @NotNull @Positive BigDecimal amount,
        String description
) {
}

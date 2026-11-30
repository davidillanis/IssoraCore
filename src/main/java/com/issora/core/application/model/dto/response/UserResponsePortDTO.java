package com.issora.core.application.model.dto.response;

import com.issora.core.application.model.UserPort;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public record UserResponsePortDTO(
        UUID id,
        String name,
        String lastName,
        String dni,
        String phone,
        LocalDate birthDate,
        String address,
        String email,
        boolean enabled,
        boolean emailVerified,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    /**
     * Reconstructs only the fields carried by this DTO. Applications are set to
     * {@code null} (not transported), never to an empty list (known to be empty).
     */
    public UserPort toPartialUserPort() {
        return new UserPort(id, name, lastName, email, dni, phone, address, enabled, emailVerified, birthDate, createdAt, updatedAt, null);
    }

    /**
     * @deprecated Use {@link #toPartialUserPort()} to make the incomplete reconstruction explicit.
     */
    @Deprecated
    public UserPort toPort() {
        return toPartialUserPort();
    }
}

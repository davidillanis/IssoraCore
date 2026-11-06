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
    public UserPort toPort(){
        return new UserPort(id, name, lastName, email, dni, phone, address, enabled, emailVerified, birthDate, createdAt, updatedAt, null);
    }
}

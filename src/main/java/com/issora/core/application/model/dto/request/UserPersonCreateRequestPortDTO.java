package com.issora.core.application.model.dto.request;

import java.time.LocalDate;
import java.util.Set;

public record UserPersonCreateRequestPortDTO(
        String name,
        String lastName,
        String dni,
        String phone,
        LocalDate birthDate,
        String address,
        String email,
        Set<String> application
) {
}
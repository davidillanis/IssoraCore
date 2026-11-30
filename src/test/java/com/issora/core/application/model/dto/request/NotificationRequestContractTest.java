package com.issora.core.application.model.dto.request;

import com.issora.core.infrastructure.mapper.MapperObject;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotificationRequestContractTest {
    @Test
    void singleTokenRequestRequiresTokenButNotMessageFields() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            assertEquals(List.of("token"), validator.validate(
                    new NotificationRequestPortDTO(" ", null, null)).stream()
                    .map(violation -> violation.getPropertyPath().toString())
                    .distinct().toList());
            assertTrue(validator.validate(new NotificationRequestPortDTO("token", null, null)).isEmpty());
        }

        NotificationRequestPortDTO request = new NotificationRequestPortDTO("token", "title", "body");
        String json = MapperObject.toJson(request);
        assertTrue(json.contains("\"token\":\"token\""));
        assertTrue(json.contains("\"title\":\"title\""));
        assertTrue(json.contains("\"body\":\"body\""));
        assertEquals(request, MapperObject.fromJson(json, NotificationRequestPortDTO.class));
    }

    @Test
    void userNotificationPreservesRecipientsAndCurrentlyHasNoValidationConstraints() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        NotificationUsersRequestPortDTO request = new NotificationUsersRequestPortDTO(
                List.of(first, second), "title", "body");

        String json = MapperObject.toJson(request);
        assertTrue(json.contains("\"userIds\":[\"" + first + "\",\"" + second + "\"]"));
        assertTrue(json.contains("\"title\":\"title\""));
        assertTrue(json.contains("\"body\":\"body\""));
        assertEquals(request, MapperObject.fromJson(json, NotificationUsersRequestPortDTO.class));

        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var violations = factory.getValidator().validate(
                    new NotificationUsersRequestPortDTO(null, null, null));
            assertTrue(violations.isEmpty());
        }
    }
}

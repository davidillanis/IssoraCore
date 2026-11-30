package com.issora.core.application.model;

import com.issora.core.application.model.dto.response.UserResponsePortDTO;
import com.issora.core.infrastructure.mapper.MapperObject;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserPortTest {
    private record PublicUser(UUID id, boolean enabled) {
    }

    private record PublicResponse(PublicUser user) {
    }

    @Test
    void toStringOnlyIncludesOperationalFields() {
        UUID id = UUID.randomUUID();
        UserPort user = privateUser(id);

        assertEquals("UserPort{id=" + id + ", enabled=true}", user.toString());
        for (String personalValue : List.of("PrivateName", "PrivateLastName",
                "private@example.com", "DNI-SENSITIVE", "PHONE-SENSITIVE",
                "ADDRESS-SENSITIVE", "1991-03-04")) {
            assertFalse(user.toString().contains(personalValue));
        }
    }

    @Test
    void explicitlySelectedPublicFieldsDoNotLeakNestedUserData() {
        UUID id = UUID.randomUUID();
        UserPort user = privateUser(id);
        String json = MapperObject.toJson(new PublicResponse(new PublicUser(user.getId(), user.isEnabled())));

        assertTrue(json.contains("\"id\":\"" + id + "\""));
        assertTrue(json.contains("\"enabled\":true"));
        assertFalse(json.contains("private@example.com"));
        assertFalse(json.contains("DNI-SENSITIVE"));
        assertFalse(json.contains("PHONE-SENSITIVE"));
        assertFalse(json.contains("ADDRESS-SENSITIVE"));
        assertFalse(json.contains("birthDate"));
        assertFalse(json.contains("applications"));
    }

    @Test
    void partialProjectionDropsMultipleApplicationsAndRoles() {
        UserPort user = privateUser(UUID.randomUUID());
        user.setApplications(List.of(new ApplicationPort(1, "admin"), new ApplicationPort(2, "reader")));

        UserResponsePortDTO projection = user.toUserResponseProjection();
        UserPort partialUser = projection.toPartialUserPort();

        assertEquals(user.getId(), partialUser.getId());
        assertEquals(user.getEmail(), partialUser.getEmail());
        assertNull(partialUser.getApplications());
        String json = MapperObject.toJson(projection);
        assertFalse(json.contains("applications"));
        assertFalse(json.contains("admin"));
        assertFalse(json.contains("reader"));
    }

    @Test
    void partialProjectionDistinguishesNotTransportedFromKnownEmptyApplications() {
        UserPort user = privateUser(UUID.randomUUID());
        user.setApplications(List.of());
        assertTrue(user.getApplications().isEmpty());
        assertNull(user.toUserResponseProjection().toPartialUserPort().getApplications());

        user.setApplications(null);
        assertNull(user.toUserResponseProjection().toPartialUserPort().getApplications());
    }

    @SuppressWarnings("deprecation")
    @Test
    void legacyMethodsDelegateToExplicitPartialProjection() {
        UserPort user = privateUser(UUID.randomUUID());
        user.setApplications(List.of(new ApplicationPort(1, "admin")));

        assertEquals(user.toUserResponseProjection(), user.toUserResponsePort());
        assertEquals(user.toUserResponseProjection().toPartialUserPort().getId(),
                user.toUserResponsePort().toPort().getId());
        assertNull(user.toUserResponsePort().toPort().getApplications());
    }

    private static UserPort privateUser(UUID id) {
        return new UserPort(id, "PrivateName", "PrivateLastName", "private@example.com",
                "DNI-SENSITIVE", "PHONE-SENSITIVE", "ADDRESS-SENSITIVE", true, false,
                LocalDate.of(1991, 3, 4), LocalDateTime.of(2026, 11, 1, 9, 0),
                LocalDateTime.of(2026, 11, 2, 10, 0), List.of());
    }
}

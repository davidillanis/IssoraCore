package com.issora.core.rest;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PublicRestExceptionTest {

    @ParameterizedTest
    @NullSource
    @EnumSource(value = HttpStatus.class, names = {"OK", "FOUND", "INTERNAL_SERVER_ERROR"})
    void rejectsMissingAndNonClientStatuses(HttpStatus status) {
        assertThrows(IllegalArgumentException.class, () -> PublicRestException.of(status, "Error", List.of()));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " "})
    void rejectsMissingAndBlankMessages(String message) {
        assertThrows(IllegalArgumentException.class,
                () -> PublicRestException.of(HttpStatus.BAD_REQUEST, message, List.of()));
    }

    @Test
    void rejectsMissingDetailsAndInvalidDetailEntries() {
        assertThrows(IllegalArgumentException.class,
                () -> PublicRestException.of(HttpStatus.BAD_REQUEST, "Error", null));
        assertThrows(IllegalArgumentException.class,
                () -> PublicRestException.of(HttpStatus.BAD_REQUEST, "Error", Collections.singletonList(null)));
        assertThrows(IllegalArgumentException.class,
                () -> PublicRestException.of(HttpStatus.BAD_REQUEST, "Error", List.of(" ")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " "})
    void rejectsBlankCodes(String code) {
        assertThrows(IllegalArgumentException.class,
                () -> PublicRestException.of(HttpStatus.BAD_REQUEST, "Error", List.of(), code));
    }

    @Test
    void keepsAnIndependentImmutableCopyOfDetails() {
        var details = new ArrayList<>(List.of("First", "Second"));
        var error = PublicRestException.of(HttpStatus.BAD_REQUEST, "Error", details, "EXAMPLE_ERROR");
        details.clear();

        assertEquals(List.of("First", "Second"), error.getDetails());
        assertThrows(UnsupportedOperationException.class, () -> error.getDetails().add("Third"));
    }
}

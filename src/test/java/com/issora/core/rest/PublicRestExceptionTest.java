package com.issora.core.rest;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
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

    @ParameterizedTest
    @NullSource
    @EnumSource(value = HttpStatus.class, names = {"OK", "FOUND", "INTERNAL_SERVER_ERROR"})
    void defaultMessageRequiresAClientStatus(HttpStatus status) {
        assertThrows(IllegalArgumentException.class, () -> PublicRestException.of(status, List.of()));
    }

    @ParameterizedTest
    @MethodSource("clientStatuses")
    void definesASpanishMessageForEveryKnownClientStatus(HttpStatus status) {
        var error = PublicRestException.of(status, List.of());

        assertEquals(status, error.getStatus());
        assertNotEquals("Error del cliente", error.getMessage());
        assertNull(error.getCode());
    }

    static Stream<HttpStatus> clientStatuses() {
        return Stream.of(HttpStatus.values()).filter(HttpStatus::is4xxClientError);
    }

    @Test
    void usesDocumentedMessagesAndFallbackForUnknownStatuses() {
        assertEquals("Solicitud incorrecta", PublicRestException.of(HttpStatus.BAD_REQUEST, List.of()).getMessage());
        assertEquals("No autenticado", PublicRestException.of(HttpStatus.UNAUTHORIZED, List.of()).getMessage());
        assertEquals("Prohibido", PublicRestException.of(HttpStatus.FORBIDDEN, List.of()).getMessage());
        assertEquals("Recurso no encontrado", PublicRestException.of(HttpStatus.NOT_FOUND, List.of()).getMessage());
        assertEquals("Conflicto", PublicRestException.of(HttpStatus.CONFLICT, List.of()).getMessage());
        assertEquals("Contenido no procesable",
                PublicRestException.of(HttpStatus.UNPROCESSABLE_CONTENT, List.of()).getMessage());
        assertEquals("Error del cliente",
                PublicRestException.of(HttpStatusCode.valueOf(499), List.of()).getMessage());
    }

    @Test
    void defaultMessageKeepsDetailsValidationAndExplicitMessagesIntact() {
        var error = PublicRestException.of(HttpStatus.CONFLICT, List.of("El pedido ya fue entregado."));
        assertEquals(List.of("El pedido ya fue entregado."), error.getDetails());
        assertEquals(List.of(), PublicRestException.of(HttpStatus.CONFLICT, List.of()).getDetails());
        assertThrows(IllegalArgumentException.class, () -> PublicRestException.of(HttpStatus.CONFLICT, null));
        assertThrows(IllegalArgumentException.class,
                () -> PublicRestException.of(HttpStatus.CONFLICT, List.of(" ")));
        assertEquals("No se puede cancelar el pedido", PublicRestException.of(
                HttpStatus.CONFLICT, "No se puede cancelar el pedido", List.of(), "ORDER_ALREADY_DELIVERED")
                .getMessage());
    }
}

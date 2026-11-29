package com.issora.core.infrastructure.graphql.dto;

import com.issora.core.domain.exception.ResourceNotFoundException;
import com.issora.core.infrastructure.graphql.utils.GraphQLResponseUtils;
import com.issora.core.infrastructure.util.EMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GraphQLResponseDTOTest {

    @Test
    void successBuildsSuccessfulResponse() {
        GraphQLResponseDTO<String> response = GraphQLResponseDTO.success("payload");

        assertTrue(response.isSuccess());
        assertEquals(EMessage.SUCCESSFUL, response.message());
        assertTrue(response.errors().isEmpty());
        assertEquals("payload", response.data());
    }

    @Test
    void errorWithListNormalizesNullToEmpty() {
        GraphQLResponseDTO<Void> response = GraphQLResponseDTO.error(EMessage.INTERNAL_SERVER_ERROR, (List<String>) null);

        assertFalse(response.isSuccess());
        assertEquals(EMessage.INTERNAL_SERVER_ERROR, response.message());
        assertTrue(response.errors().isEmpty());
    }

    @Test
    void errorWithStringWrapsSingleError() {
        GraphQLResponseDTO<Void> response = GraphQLResponseDTO.error(EMessage.RESOURCE_NOT_FOUND, "not found");

        assertFalse(response.isSuccess());
        assertEquals(List.of("not found"), response.errors());
    }

    @Test
    void nullExceptionMessagesProduceErrorResponses() {
        var response = GraphQLResponseUtils.responseCore((Runnable) () -> { throw new RuntimeException(); });
        assertFalse(response.isSuccess());
        assertEquals(List.of(EMessage.ERROR_GENERIC.getMessage()), response.errors());
        assertEquals(response.errors(),
                GraphQLResponseDTO.error(EMessage.INTERNAL_SERVER_ERROR, (String) null).errors());
    }

    @Test
    void missingResourcesAreClassifiedWithoutExposingExceptionMessages() {
        assertMissing(GraphQLResponseUtils.responseCore((Supplier<Object>) () -> null));
        assertMissing(GraphQLResponseUtils.responseCore((Supplier<Object>) () -> {
            throw new ResourceNotFoundException("private diagnostic");
        }));
        assertMissing(GraphQLResponseUtils.responseCore((Runnable) () -> {
            throw new ResourceNotFoundException("private diagnostic");
        }));
    }

    @Test
    void unexpectedFailuresUsePublicErrorInsteadOfExceptionMessage() {
        assertInternalError(GraphQLResponseUtils.responseCore((Supplier<Object>) () -> {
            throw new IllegalStateException("private diagnostic");
        }));
        assertInternalError(GraphQLResponseUtils.responseCore((Runnable) () -> {
            throw new IllegalStateException("private diagnostic");
        }));
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void unexpectedFailureIsLoggedWithOriginalException(CapturedOutput output) {
        var response = GraphQLResponseUtils.responseCore((Runnable) () -> {
            throw new IllegalStateException("private diagnostic");
        });
        assertInternalError(response);
        assertTrue(output.getOut().contains("GraphQL operation failed"));
        assertTrue(output.getOut().contains("IllegalStateException: private diagnostic"));
    }

    private static void assertMissing(GraphQLResponseDTO<?> response) {
        assertFalse(response.isSuccess());
        assertEquals(EMessage.RESOURCE_NOT_FOUND, response.message());
        assertEquals(List.of(EMessage.RESOURCE_NOT_FOUND.getMessage()), response.errors());
    }

    private static void assertInternalError(GraphQLResponseDTO<?> response) {
        assertFalse(response.isSuccess());
        assertEquals(EMessage.INTERNAL_SERVER_ERROR, response.message());
        assertEquals(List.of(EMessage.ERROR_GENERIC.getMessage()), response.errors());
    }
}

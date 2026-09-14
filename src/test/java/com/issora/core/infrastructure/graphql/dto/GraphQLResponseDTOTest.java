package com.issora.core.infrastructure.graphql.dto;

import com.issora.core.infrastructure.util.EMessage;
import org.junit.jupiter.api.Test;

import java.util.List;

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
        var response = com.issora.core.infrastructure.graphql.utils.GraphQLResponseUtils
                .responseCore((Runnable) () -> { throw new RuntimeException(); });
        assertFalse(response.isSuccess());
        assertEquals(List.of(EMessage.ERROR_GENERIC.getMessage()), response.errors());
        assertEquals(response.errors(),
                GraphQLResponseDTO.error(EMessage.INTERNAL_SERVER_ERROR, (String) null).errors());
    }
}

package com.issora.core.infrastructure.graphql.dto;

import com.issora.core.infrastructure.util.EMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

public record GraphQLResponseDTO<T>(
        boolean isSuccess,
        EMessage message,
        List<String> errors,
        T data
) {

    private static final Logger log = LoggerFactory.getLogger(GraphQLResponseDTO.class);

    public GraphQLResponseDTO {
        errors = errors == null ? Collections.emptyList() : errors;
    }

    public static <T> GraphQLResponseDTO<T> success(T data) {
        return new GraphQLResponseDTO<>(true, EMessage.SUCCESSFUL, Collections.emptyList(), data);
    }

    public static <T> GraphQLResponseDTO<T> error(EMessage message, List<String> errors) {
        return logError(new GraphQLResponseDTO<>(false, message, errors, null));
    }

    public static <T> GraphQLResponseDTO<T> error(EMessage message, String error) {
        return logError(new GraphQLResponseDTO<>(false, message, List.of(Objects.toString(error, EMessage.ERROR_GENERIC.getMessage())), null));
    }

    private static <T> GraphQLResponseDTO<T> logError(GraphQLResponseDTO<T> response) {
        log.error("GraphQL operation failed: {}", response);
        return response;
    }
}

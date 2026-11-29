package com.issora.core.infrastructure.graphql.dto;

import com.issora.core.infrastructure.util.EMessage;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

public record GraphQLResponseDTO<T>(
        boolean isSuccess,
        EMessage message,
        List<String> errors,
        T data
) {

    public GraphQLResponseDTO {
        errors = errors == null ? Collections.emptyList() : errors;
    }

    public static <T> GraphQLResponseDTO<T> success(T data) {
        return new GraphQLResponseDTO<>(true, EMessage.SUCCESSFUL, Collections.emptyList(), data);
    }

    public static <T> GraphQLResponseDTO<T> error(EMessage message, List<String> errors) {
        return new GraphQLResponseDTO<>(false, message, errors, null);
    }

    public static <T> GraphQLResponseDTO<T> error(EMessage message, String error) {
        return new GraphQLResponseDTO<>(false, message, List.of(Objects.toString(error, EMessage.ERROR_GENERIC.getMessage())), null);
    }
}

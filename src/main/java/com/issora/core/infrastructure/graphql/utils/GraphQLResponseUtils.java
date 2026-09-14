package com.issora.core.infrastructure.graphql.utils;

import com.issora.core.infrastructure.graphql.dto.GraphQLResponseDTO;
import com.issora.core.infrastructure.util.EMessage;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

public final class GraphQLResponseUtils {

    private GraphQLResponseUtils() {
    }

    public static <T> GraphQLResponseDTO<T> responseCore(Supplier<T> action) {
        try {
            T result = action.get();
            if (result == null) {
                return GraphQLResponseDTO.error(EMessage.RESOURCE_NOT_FOUND, List.of("Resource not found"));
            }
            return GraphQLResponseDTO.success(result);
        } catch (Exception e) {
            return GraphQLResponseDTO.error(EMessage.INTERNAL_SERVER_ERROR, List.of(Objects.toString(e.getMessage(), EMessage.ERROR_GENERIC.getMessage())));
        }
    }

    public static GraphQLResponseDTO<Void> responseCore(Runnable action) {
        try {
            action.run();
            return GraphQLResponseDTO.success(null);
        } catch (Exception e) {
            return GraphQLResponseDTO.error(EMessage.INTERNAL_SERVER_ERROR, List.of(Objects.toString(e.getMessage(), EMessage.ERROR_GENERIC.getMessage())));
        }
    }
}

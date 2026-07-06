package com.issora.core.infrastructure.graphql.utils;

import com.issora.core.infrastructure.graphql.dto.GraphQLResponseDTO;
import com.issora.core.infrastructure.util.EMessage;

import java.util.List;
import java.util.function.Supplier;

public class GraphQLResponseUtils {

    public <T> GraphQLResponseDTO<T> responseCore(Supplier<T> action) {
        try {
            T result = action.get();
            if (result == null) {
                return GraphQLResponseDTO.error(EMessage.RESOURCE_NOT_FOUND, List.of("Resource not found"));
            }
            return GraphQLResponseDTO.success(result);
        } catch (Exception e) {
            return GraphQLResponseDTO.error(EMessage.INTERNAL_SERVER_ERROR, List.of(e.getMessage()));
        }
    }

    public GraphQLResponseDTO<Void> responseCore(Runnable action) {
        try {
            action.run();
            return GraphQLResponseDTO.success(null);
        } catch (Exception e) {
            return GraphQLResponseDTO.error(EMessage.INTERNAL_SERVER_ERROR, List.of(e.getMessage()));
        }
    }
}

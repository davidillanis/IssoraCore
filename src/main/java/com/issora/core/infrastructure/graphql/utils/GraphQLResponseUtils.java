package com.issora.core.infrastructure.graphql.utils;

import com.issora.core.domain.exception.ResourceNotFoundException;
import com.issora.core.infrastructure.graphql.dto.GraphQLResponseDTO;
import com.issora.core.infrastructure.util.EMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.function.Supplier;

public final class GraphQLResponseUtils {

    private static final Logger log = LoggerFactory.getLogger(GraphQLResponseUtils.class);

    private GraphQLResponseUtils() {
    }

    public static <T> GraphQLResponseDTO<T> responseCore(Supplier<T> action) {
        try {
            T result = action.get();
            if (result == null) {
                return notFound();
            }
            return GraphQLResponseDTO.success(result);
        } catch (Exception e) {
            return errorResponse(e);
        }
    }

    public static GraphQLResponseDTO<Void> responseCore(Runnable action) {
        try {
            action.run();
            return GraphQLResponseDTO.success(null);
        } catch (Exception e) {
            return errorResponse(e);
        }
    }

    private static <T> GraphQLResponseDTO<T> errorResponse(Exception e) {
        if (e instanceof ResourceNotFoundException) {
            return notFound();
        }
        log.error("GraphQL operation failed", e);
        return GraphQLResponseDTO.error(EMessage.INTERNAL_SERVER_ERROR,
                List.of(EMessage.ERROR_GENERIC.getMessage()));
    }

    private static <T> GraphQLResponseDTO<T> notFound() {
        return GraphQLResponseDTO.error(EMessage.RESOURCE_NOT_FOUND,
                List.of(EMessage.RESOURCE_NOT_FOUND.getMessage()));
    }
}

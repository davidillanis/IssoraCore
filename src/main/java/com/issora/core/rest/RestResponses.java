package com.issora.core.rest;

import com.issora.core.domain.exception.ConflictException;
import com.issora.core.domain.exception.ResourceNotFoundException;
import com.issora.core.infrastructure.util.EMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

/** Builds responses for REST controller operations. */
public final class RestResponses {

    private static final Logger log = LoggerFactory.getLogger(RestResponses.class);

    private RestResponses() {
    }

    /**
     * Runs a lookup once. An empty optional represents an absent resource.
     * Adapt a nullable service result with {@link Optional#ofNullable(Object)}.
     */
    public static <T> ResponseEntity<RestResponse<T>> get(Supplier<Optional<T>> query) {
        try {
            Optional<T> result = Objects.requireNonNull(query.get(), "REST lookup returned a null Optional");
            if (result.isEmpty()) {
                return failure(HttpStatus.NOT_FOUND, EMessage.RESOURCE_NOT_FOUND, null);
            }
            return ResponseEntity.ok(new RestResponse<>(
                    true, EMessage.SUCCESSFUL.getMessage(), null, null, result.get()));
        } catch (PublicRestException error) {
            return ResponseEntity.status(error.getStatus()).body(new RestResponse<>(
                    false, error.getMessage(), error.getCode(), error.getDetails(), null));
        } catch (ResourceNotFoundException error) {
            return failure(HttpStatus.NOT_FOUND, EMessage.RESOURCE_NOT_FOUND, error.getPublicMessage());
        } catch (ConflictException error) {
            return failure(HttpStatus.CONFLICT, EMessage.CONFLICT, error.getMessage());
        } catch (Exception error) {
            log.error("REST lookup failed", error);
            return failure(HttpStatus.INTERNAL_SERVER_ERROR, EMessage.INTERNAL_SERVER_ERROR,
                    EMessage.ERROR_GENERIC.getMessage());
        }
    }

    private static <T> ResponseEntity<RestResponse<T>> failure(HttpStatus status, EMessage message, String detail) {
        String publicDetail = detail == null || detail.isBlank() ? message.getMessage() : detail;
        return ResponseEntity.status(status).body(new RestResponse<>(
                false, message.getMessage(), null, List.of(publicDetail), null));
    }
}

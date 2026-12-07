package com.issora.core.rest;

import com.issora.core.domain.exception.ConflictException;
import com.issora.core.domain.exception.ResourceNotFoundException;
import com.issora.core.infrastructure.util.EMessage;
import com.issora.core.infrastructure.util.ValidationErrors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;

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
        return respond("lookup", () -> {
            Optional<T> result = Objects.requireNonNull(query.get(), "REST lookup returned a null Optional");
            if (result.isEmpty()) {
                return failure(HttpStatus.NOT_FOUND, EMessage.RESOURCE_NOT_FOUND, null);
            }
            return success(HttpStatus.OK, result.get());
        });
    }

    /** Creates a resource with HTTP 201 after successful request validation. */
    public static <T> ResponseEntity<RestResponse<T>> create(BindingResult binding, Supplier<T> action) {
        return create(binding, null, action);
    }

    /**
     * Creates a resource or returns HTTP 400 with the field and object errors.
     * A validation code, when supplied, must contain a non-blank value.
     * The action runs once for valid requests and must return the created resource.
     */
    public static <T> ResponseEntity<RestResponse<T>> create(
            BindingResult binding, String validationCode, Supplier<T> action) {
        checkValidationCode(validationCode);
        if (binding.hasErrors()) {
            return validationFailure(binding, validationCode);
        }
        return respond("creation", () -> success(HttpStatus.CREATED,
                Objects.requireNonNull(action.get(), "REST creation returned null")));
    }

    /**
     * Returns a collection with HTTP 200. An empty list remains an empty list in the response.
     * The query must return a non-null list.
     */
    public static <T> ResponseEntity<RestResponse<List<T>>> getAll(Supplier<? extends List<T>> query) {
        return respond("list query", () -> success(HttpStatus.OK,
                Objects.requireNonNull(query.get(), "REST list query returned null")));
    }

    /**
     * Runs an action and returns its result, such as a page built by the application.
     * The status must be a 2xx status that permits a response body. Unlike
     * {@link #create(BindingResult, Supplier)}, the result may be null for
     * actions without data; the response still has a body with {@code data: null}.
     */
    public static <T> ResponseEntity<RestResponse<T>> execute(HttpStatusCode status, Supplier<T> action) {
        checkExecutionStatus(status);
        return respond("operation", () -> success(status, action.get()));
    }

    /** Runs an action only when the request has no field or object validation errors. */
    public static <T> ResponseEntity<RestResponse<T>> execute(
            BindingResult binding, HttpStatusCode status, Supplier<T> action) {
        return execute(binding, null, status, action);
    }

    /** As above, with an optional non-blank code for validation failures. */
    public static <T> ResponseEntity<RestResponse<T>> execute(
            BindingResult binding, String validationCode, HttpStatusCode status, Supplier<T> action) {
        checkValidationCode(validationCode);
        checkExecutionStatus(status);
        if (binding.hasErrors()) {
            return validationFailure(binding, validationCode);
        }
        return execute(status, action);
    }

    private static void checkValidationCode(String validationCode) {
        if (validationCode != null && validationCode.isBlank()) {
            throw new IllegalArgumentException("A validation code must not be blank");
        }
    }

    private static void checkExecutionStatus(HttpStatusCode status) {
        if (status == null || !status.is2xxSuccessful() || status.value() == HttpStatus.NO_CONTENT.value()
                || status.value() == HttpStatus.RESET_CONTENT.value()) {
            throw new IllegalArgumentException("REST execution requires a 2xx status that permits a body");
        }
    }

    private static <T> ResponseEntity<RestResponse<T>> validationFailure(BindingResult binding, String code) {
        return ResponseEntity.badRequest().body(new RestResponse<>(
                false, EMessage.ERROR_VALIDATION.getMessage(), code, ValidationErrors.from(binding), null));
    }

    private static <T> ResponseEntity<RestResponse<T>> respond(
            String operation, Supplier<ResponseEntity<RestResponse<T>>> response) {
        try {
            return response.get();
        } catch (PublicRestException error) {
            return ResponseEntity.status(error.getStatus()).body(new RestResponse<>(
                    false, error.getMessage(), error.getCode(), error.getDetails(), null));
        } catch (ResourceNotFoundException error) {
            return failure(HttpStatus.NOT_FOUND, EMessage.RESOURCE_NOT_FOUND, error.getPublicMessage());
        } catch (ConflictException error) {
            return failure(HttpStatus.CONFLICT, EMessage.CONFLICT, error.getMessage());
        } catch (Exception error) {
            log.error("REST {} failed", operation, error);
            return failure(HttpStatus.INTERNAL_SERVER_ERROR, EMessage.INTERNAL_SERVER_ERROR,
                    EMessage.ERROR_GENERIC.getMessage());
        }
    }

    private static <T> ResponseEntity<RestResponse<T>> success(HttpStatusCode status, T data) {
        return ResponseEntity.status(status).body(new RestResponse<>(
                true, EMessage.SUCCESSFUL.getMessage(), null, null, data));
    }

    private static <T> ResponseEntity<RestResponse<T>> failure(HttpStatus status, EMessage message, String detail) {
        String publicDetail = detail == null || detail.isBlank() ? message.getMessage() : detail;
        return ResponseEntity.status(status).body(new RestResponse<>(
                false, message.getMessage(), null, List.of(publicDetail), null));
    }
}

package com.issora.core.infrastructure.util;

import com.issora.core.domain.exception.ResourceNotFoundException;
import com.issora.core.infrastructure.dto.response.GenericResponse;
import com.issora.core.infrastructure.dto.response.ResponseStatusDTO;
import com.issora.core.infrastructure.entity.GenericEntity;
import com.issora.core.infrastructure.mapper.MapperObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Supplier;
import java.util.function.Function;
import java.util.Objects;

/**
 * Utility class for standardizing controller responses in Spring-based REST APIs.
 *
 * <p>Encapsulates common patterns for:
 * <ul>
 *     <li>Handling validation errors and exceptions</li>
 *     <li>Building structured responses for CRUD operations</li>
 *     <li>Mapping entities to DTOs</li>
 *     <li>Asynchronous response handling with {@link CompletableFuture}</li>
 * </ul>
 *
 * <p>This class is static and non-instantiable.
 */
public final class BaseResponseUtils {

    private static final Logger log = LoggerFactory.getLogger(BaseResponseUtils.class);

    private BaseResponseUtils() {
    }

    /**
     * Executes a {@code POST} or {@code PUT} operation that returns a result (DTO/data).
     *
     * @param binding BindingResult from @Valid validation
     * @param action  Supplier that provides the result object
     * @return        {@link ResponseEntity} with 201 (CREATED) and wrapped response,
     *                or 400/500 depending on error
     */
    public static <T> ResponseEntity<ResponseStatusDTO<T>> responseCore(BindingResult binding, Supplier<T> action) {
        if (binding.hasErrors()) {
            return badRequest(binding);
        }
        try {
            T result = action.get();
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ResponseStatusDTO.of(true, EMessage.SUCCESSFUL, null, result));
        } catch (Exception e) {
            return errorResponse(e);
        }
    }

    public static <T> ResponseEntity<ResponseStatusDTO<T>> responseCore(BindingResult binding, HttpStatus status, Supplier<T> action) {
        if (binding.hasErrors()) {
            return badRequest(binding);
        }
        try {
            T result = action.get();
            if(status==null) status=HttpStatus.CREATED;

            return ResponseEntity.status(status).body(ResponseStatusDTO.of(true, EMessage.SUCCESSFUL, null, result));
        } catch (Exception e) {
            return errorResponse(e);
        }
    }

    /**
     * Executes a {@code POST} or {@code PUT} operation without returning any data.
     *
     * @param binding BindingResult from @Valid validation
     * @param action  Runnable operation
     * @return        {@link ResponseEntity} with 201 (CREATED) or error response
     */
    public static ResponseEntity<ResponseStatusDTO<Void>> responseCore(BindingResult binding, Runnable action) {
        if (binding.hasErrors()) {
            return badRequest(binding);
        }
        try {
            action.run();
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ResponseStatusDTO.of(true, EMessage.SUCCESSFUL, null));
        } catch (Exception e) {
            return errorResponse(e);
        }
    }

    public static ResponseEntity<ResponseStatusDTO<Void>> responseCore(BindingResult binding, HttpStatus status, Runnable action) {
        if (binding.hasErrors()) {
            return badRequest(binding);
        }
        try {
            action.run();
            if(status==null) status=HttpStatus.CREATED;

            return ResponseEntity.status(status).body(ResponseStatusDTO.of(true, EMessage.SUCCESSFUL, null));
        } catch (Exception e) {
            return errorResponse(e);
        }
    }

    /**
     * Executes a {@code DELETE} operation and returns a standard success or not found response.
     *
     * @param action The delete action
     * @return       200 OK if successful, 404 for a missing resource, or 500 for an unexpected failure
     */
    public static ResponseEntity<ResponseStatusDTO<Void>> responseCore(Runnable action) {
        try {
            action.run();
            return ResponseEntity.ok(ResponseStatusDTO.of(true, EMessage.SUCCESSFUL, null));
        } catch (Exception e) {
            return errorResponse(e);
        }
    }

    public static ResponseEntity<ResponseStatusDTO<Void>> responseCore(HttpStatus status, Runnable action) {
        try {
            action.run();
            if(status==null) status=HttpStatus.CREATED;
            return ResponseEntity.status(status).body(ResponseStatusDTO.of(true, EMessage.SUCCESSFUL, null));
        } catch (Exception e) {
            return errorResponse(e);
        }
    }

    /**
     * Finds a single object by ID and returns 200 or 404 based on the result.
     *
     * @param supplier Supplier that fetches the object
     * @return         200 with object if found, 404 if {@code null}
     */
    public static <T> ResponseEntity<ResponseStatusDTO<T>> responseCore(Supplier<T> supplier) {
        try {
            T result = supplier.get();
            if (result == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(ResponseStatusDTO.of(false, EMessage.RESOURCE_NOT_FOUND, List.of(EMessage.RESOURCE_NOT_FOUND.getMessage())));
            }
            return ResponseEntity.status(HttpStatus.OK)
                    .body(ResponseStatusDTO.of(true, EMessage.SUCCESSFUL, null, result));
        } catch (Exception e) {
            return errorResponse(e);
        }
    }

    public static <T> ResponseEntity<ResponseStatusDTO<T>> responseCore(HttpStatus status, Supplier<T> supplier) {
        try {
            T result = supplier.get();
            if (result == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(ResponseStatusDTO.of(false, EMessage.RESOURCE_NOT_FOUND, List.of(EMessage.RESOURCE_NOT_FOUND.getMessage())));
            }
            if(status==null) status=HttpStatus.CREATED;
            return ResponseEntity.status(status)
                    .body(ResponseStatusDTO.of(true, EMessage.SUCCESSFUL, null, result));
        } catch (Exception e) {
            return errorResponse(e);
        }
    }

    /**
     * Returns a list as a {@code 200 OK} response or {@code 204 No Content} if empty.
     *
     * @param list The list of already mapped DTOs
     * @param <T>  DTO type extending {@link GenericResponse}
     * @return     already completed CompletableFuture with response entity
     */
    public static <T extends GenericResponse<?>> CompletableFuture<ResponseEntity<?>> listResponse(List<T> list) {
        return listOk(list);
    }

    /**
     * Returns a list as a {@code 200 OK} response or {@code 204 No Content} if empty.
     *
     * @param entities The list of elements
     * @param <T>      Element type
     * @return         CompletableFuture with response entity
     */
    public static <T> CompletableFuture<ResponseEntity<?>> list(List<T> entities) {
        return listOk(entities);
    }

    /**
     * Maps a list of {@link GenericEntity} to a list of DTOs and wraps in response.
     * Runs asynchronously without an explicit executor and converts entire entities
     * through intermediate maps. This can access lazy JPA relationships outside the
     * caller's transaction. Prefer mapping explicitly inside the transactional service,
     * then passing the DTO list to {@link #list(List)}.
     *
     * @param entities List of entities
     * @param dtoClass Target DTO class
     * @param <T>      DTO type
     * @return         200 OK with mapped DTO list or 204 No Content
     * @deprecated Retained for compatibility. Do not pass managed JPA entities or lazy
     *             relationships; map to DTOs inside the transaction instead.
     */
    @Deprecated
    public static <T extends GenericResponse<?>> CompletableFuture<ResponseEntity<?>> listMapped(List<? extends GenericEntity> entities, Class<T> dtoClass) {
        return CompletableFuture.supplyAsync(() -> {
            if (entities == null || entities.isEmpty()) {
                return ResponseEntity.noContent().build();
            }
            List<T> mappedList = entities.stream()
                    .map(entity -> MapperObject.toEntity(MapperObject.toMap(entity), dtoClass))
                    .toList();
            return ResponseEntity.ok(mappedList);
        });
    }

    /**
     * Maps ordinary objects on the calling thread without intermediate maps.
     * For JPA entities, invoke within the service transaction while required
     * relationships are available. This method does not open a transaction.
     * Empty or null input produces 204, otherwise 200 with the mapped list.
     */
    public static <S, T> ResponseEntity<?> mappedList(
            List<S> entities, Function<? super S, ? extends T> mapper) {
        Objects.requireNonNull(mapper, "Mapper cannot be null");
        if (entities == null || entities.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(entities.stream().map(mapper).toList());
    }

    /**
     * Executes an asynchronous list-fetching operation and returns proper response.
     *
     * @param listSupplier Supplier of future list
     * @param <T>          DTO type
     * @return             200 OK or 204 No Content or 500 on failure
     */
    public static <T extends GenericResponse<?>> CompletableFuture<ResponseEntity<?>> asyncList(Supplier<CompletableFuture<List<T>>> listSupplier) {
        try {
            return listSupplier.get()
                    .<ResponseEntity<?>>thenApply(list -> list.isEmpty()
                            ? ResponseEntity.noContent().build() : ResponseEntity.ok(list))
                    .exceptionally(BaseResponseUtils::asyncError);
        } catch (Exception e) {
            return CompletableFuture.completedFuture(asyncError(e));
        }
    }

    /**
     * Legacy signature: failure status and message no longer override error classification.
     * Use {@link #customResponse(HttpStatus, EMessage, Supplier)} for new callers.
     *
     * @deprecated failure responses are classified as 404 or 500 independently of these parameters
     */
    @Deprecated
    public static <T> ResponseEntity<ResponseStatusDTO<T>> customResponse(HttpStatus statusSuccess, HttpStatus statusFail,
                                                                    EMessage messageSuccess, EMessage messageFail,
                                                                    Supplier<T> supplier) {
        return customResponse(statusSuccess, messageSuccess, supplier);
    }

    /**
     * Wraps a custom operation with the configured success status and message.
     * Missing resources become 404; unexpected exceptions become 500.
     */
    public static <T> ResponseEntity<ResponseStatusDTO<T>> customResponse(HttpStatus statusSuccess,
                                                                            EMessage messageSuccess, Supplier<T> supplier) {
        try {
            return ResponseEntity.status(statusSuccess)
                    .body(ResponseStatusDTO.of(true, messageSuccess, null, supplier.get()));
        } catch (Exception e) {
            return errorResponse(e);
        }
    }

    /**
     * @deprecated failure responses are classified as 404 or 500 independently of these parameters
     */
    @Deprecated
    public static ResponseEntity<ResponseStatusDTO<Void>> customResponse(HttpStatus statusSuccess, HttpStatus statusFail,
                                                                    EMessage messageSuccess, EMessage messageFail,
                                                                    Runnable runnable) {
        return customResponse(statusSuccess, messageSuccess, runnable);
    }

    public static ResponseEntity<ResponseStatusDTO<Void>> customResponse(HttpStatus statusSuccess,
                                                                           EMessage messageSuccess, Runnable runnable) {
        try {
            runnable.run();
            return ResponseEntity.status(statusSuccess)
                    .body(ResponseStatusDTO.of(true, messageSuccess, null, null));
        } catch (Exception e) {
            return errorResponse(e);
        }
    }

    /**
     * Builds a 400 Bad Request response from binding result.
     */
    private static <T> ResponseEntity<ResponseStatusDTO<T>> badRequest(BindingResult binding) {
        return ResponseEntity.badRequest()
                .body(ResponseStatusDTO.fromBindingResult(binding, EMessage.ERROR_VALIDATION));
    }

    private static <T> ResponseEntity<ResponseStatusDTO<T>> errorResponse(Exception e) {
        if (e instanceof ResourceNotFoundException) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ResponseStatusDTO.of(false, EMessage.RESOURCE_NOT_FOUND,
                            List.of(EMessage.RESOURCE_NOT_FOUND.getMessage())));
        }
        log.error("REST operation failed", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ResponseStatusDTO.of(false, EMessage.INTERNAL_SERVER_ERROR,
                        List.of(EMessage.ERROR_GENERIC.getMessage())));
    }

    private static <T> CompletableFuture<ResponseEntity<?>> listOk(List<T> list) {
        return CompletableFuture.completedFuture(
                list == null || list.isEmpty() ? ResponseEntity.noContent().build() : ResponseEntity.ok(list));
    }

    private static ResponseEntity<?> asyncError(Throwable e) {
        Throwable cause = e;
        while (cause instanceof CompletionException && cause.getCause() != null) {
            cause = cause.getCause();
        }
        if (cause instanceof ResourceNotFoundException) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ResponseStatusDTO.of(
                    false, EMessage.RESOURCE_NOT_FOUND,
                    List.of(EMessage.RESOURCE_NOT_FOUND.getMessage())));
        }
        log.error("Asynchronous REST operation failed", cause);
        return ResponseEntity.internalServerError().body(ResponseStatusDTO.of(
                false, EMessage.INTERNAL_SERVER_ERROR,
                List.of(EMessage.ERROR_GENERIC.getMessage())));
    }
}

package com.issora.core.infrastructure.util;

import com.issora.core.infrastructure.dto.response.GenericResponse;
import com.issora.core.infrastructure.dto.response.ResponseStatusDTO;
import com.issora.core.infrastructure.entity.GenericEntity;
import com.issora.core.infrastructure.mapper.MapperObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;

import java.util.List;
import java.util.concurrent.CompletableFuture;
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
            return internalError(e);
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
            return internalError(e);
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
            return internalError(e);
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
            return internalError(e);
        }
    }

    /**
     * Executes a {@code DELETE} operation and returns a standard success or not found response.
     *
     * @param action The delete action
     * @return       200 OK if successful, 404 if exception is thrown
     */
    public static ResponseEntity<ResponseStatusDTO<Void>> responseCore(Runnable action) {
        try {
            action.run();
            return ResponseEntity.ok(ResponseStatusDTO.of(true, EMessage.SUCCESSFUL, null));
        } catch (Exception e) {
            return notFound(e);
        }
    }

    public static ResponseEntity<ResponseStatusDTO<Void>> responseCore(HttpStatus status, Runnable action) {
        try {
            action.run();
            if(status==null) status=HttpStatus.CREATED;
            return ResponseEntity.status(status).body(ResponseStatusDTO.of(true, EMessage.SUCCESSFUL, null));
        } catch (Exception e) {
            return notFound(e);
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
                        .body(ResponseStatusDTO.of(false, EMessage.RESOURCE_NOT_FOUND, List.of("This resource does not exist")));
            }
            return ResponseEntity.status(HttpStatus.OK)
                    .body(ResponseStatusDTO.of(true, EMessage.SUCCESSFUL, null, result));
        } catch (Exception e) {
            return notFound(e);
        }
    }

    public static <T> ResponseEntity<ResponseStatusDTO<T>> responseCore(HttpStatus status, Supplier<T> supplier) {
        try {
            T result = supplier.get();
            if (result == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(ResponseStatusDTO.of(false, EMessage.RESOURCE_NOT_FOUND, List.of("This resource does not exist")));
            }
            if(status==null) status=HttpStatus.CREATED;
            return ResponseEntity.status(status)
                    .body(ResponseStatusDTO.of(true, EMessage.SUCCESSFUL, null, result));
        } catch (Exception e) {
            return notFound(e);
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
     * Runs on the common pool for legacy compatibility; avoid passing managed
     * JPA entities. Prefer {@link #mappedList(List, Function)} in the service transaction.
     *
     * @param entities List of entities
     * @param dtoClass Target DTO class
     * @param <T>      DTO type
     * @return         200 OK with mapped DTO list or 204 No Content
     */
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
     * Allows any custom operation and wraps result in a 201 CREATED response.
     *
     * @param supplier The result provider
     * @return         201 CREATED with response or 404 on failure
     */
    public static <T> ResponseEntity<ResponseStatusDTO<T>> customResponse(HttpStatus statusSuccess, HttpStatus statusFail,
                                                                   EMessage messageSuccess, EMessage messageFail,
                                                                   Supplier<T> supplier) {
        try {
            return ResponseEntity.status(statusSuccess)
                    .body(ResponseStatusDTO.of(true, messageSuccess, null, supplier.get()));
        } catch (Exception e) {
            return httpStatusCustom(e, statusFail, messageFail);
        }
    }

    public static ResponseEntity<ResponseStatusDTO<Void>> customResponse(HttpStatus statusSuccess, HttpStatus statusFail,
                                                                   EMessage messageSuccess, EMessage messageFail,
                                                                   Runnable runnable) {
        try {
            runnable.run();
            return ResponseEntity.status(statusSuccess)
                    .body(ResponseStatusDTO.of(true, messageSuccess, null, null));
        } catch (Exception e) {
            return httpStatusCustom(e, statusFail, messageFail);
        }
    }

    /**
     * Builds a 400 Bad Request response from binding result.
     */
    private static <T> ResponseEntity<ResponseStatusDTO<T>> badRequest(BindingResult binding) {
        return ResponseEntity.badRequest()
                .body(ResponseStatusDTO.fromBindingResult(binding, EMessage.ERROR_VALIDATION));
    }

    /**
     * Builds a 500 Internal Server Error response from exception.
     */
    private static <T> ResponseEntity<ResponseStatusDTO<T>> internalError(Exception e) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ResponseStatusDTO.of(false, EMessage.INTERNAL_SERVER_ERROR, List.of(Objects.toString(e.getMessage(), EMessage.ERROR_GENERIC.getMessage()))));
    }

    /**
     * Builds a 404 Not Found response from exception.
     */
    private static <T> ResponseEntity<ResponseStatusDTO<T>> notFound(Exception e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ResponseStatusDTO.of(false, EMessage.RESOURCE_NOT_FOUND, List.of(Objects.toString(e.getMessage(), EMessage.ERROR_GENERIC.getMessage()))));
    }

    private static <T> ResponseEntity<ResponseStatusDTO<T>> httpStatusCustom(Exception e, HttpStatus status, EMessage message) {
        return ResponseEntity.status(status)
                .body(ResponseStatusDTO.of(false, message, List.of(Objects.toString(e.getMessage(), EMessage.ERROR_GENERIC.getMessage()))));
    }

    private static <T> CompletableFuture<ResponseEntity<?>> listOk(List<T> list) {
        return CompletableFuture.completedFuture(
                list == null || list.isEmpty() ? ResponseEntity.noContent().build() : ResponseEntity.ok(list));
    }

    private static ResponseEntity<?> asyncError(Throwable e) {
        return ResponseEntity.internalServerError().body(ResponseStatusDTO.of(
                false, EMessage.INTERNAL_SERVER_ERROR,
                List.of(Objects.toString(e.getMessage(), EMessage.ERROR_GENERIC.getMessage()))));
    }
}

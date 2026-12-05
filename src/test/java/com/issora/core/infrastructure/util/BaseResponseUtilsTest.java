package com.issora.core.infrastructure.util;

import com.issora.core.domain.exception.ConflictException;
import com.issora.core.domain.exception.ResourceNotFoundException;
import com.issora.core.infrastructure.dto.response.GenericResponse;
import com.issora.core.infrastructure.dto.response.ResponseStatusDTO;
import com.issora.core.infrastructure.entity.GenericEntity;
import com.issora.core.infrastructure.mapper.MapperObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Supplier;
import static org.junit.jupiter.api.Assertions.*;

class BaseResponseUtilsTest {
    private record SimpleEntity(String name) implements GenericEntity {}

    private record SimpleResponse(String name) implements GenericResponse<SimpleEntity> {}

    @Test
    void successContractsRemainStableAndUnexpectedFailuresAreServerErrors() {
        var success = BaseResponseUtils.responseCore((Supplier<Object>) () -> "payload");
        assertEquals(HttpStatus.OK, success.getStatusCode());
        assertEquals("{\"isSuccess\":true,\"message\":\"Successful operation\",\"errors\":null,\"data\":\"payload\"}",
                MapperObject.toJson(success.getBody()));
        var failure = BaseResponseUtils.responseCore((Supplier<Object>) () -> {
            throw new IllegalStateException("private diagnostic");
        });
        assertFailure(failure, HttpStatus.INTERNAL_SERVER_ERROR, EMessage.INTERNAL_SERVER_ERROR,
                EMessage.ERROR_GENERIC.getMessage());
        var binding = new BeanPropertyBindingResult(new Object(), "request");
        assertEquals(HttpStatus.CREATED,
                BaseResponseUtils.responseCore(binding, (Supplier<Object>) () -> "created").getStatusCode());
    }

    @Test
    void missingResourcesAreNotFoundAcrossOverloads() {
        Supplier<Object> missing = () -> { throw new ResourceNotFoundException("secret resource id"); };
        Runnable deleteMissing = () -> { throw new ResourceNotFoundException("secret resource id"); };
        var binding = new BeanPropertyBindingResult(new Object(), "request");
        assertFailure(BaseResponseUtils.responseCore(missing), HttpStatus.NOT_FOUND,
                EMessage.RESOURCE_NOT_FOUND, EMessage.RESOURCE_NOT_FOUND.getMessage());
        assertFailure(BaseResponseUtils.responseCore(HttpStatus.ACCEPTED, missing), HttpStatus.NOT_FOUND,
                EMessage.RESOURCE_NOT_FOUND, EMessage.RESOURCE_NOT_FOUND.getMessage());
        assertFailure(BaseResponseUtils.responseCore(deleteMissing), HttpStatus.NOT_FOUND,
                EMessage.RESOURCE_NOT_FOUND, EMessage.RESOURCE_NOT_FOUND.getMessage());
        assertFailure(BaseResponseUtils.responseCore(HttpStatus.ACCEPTED, deleteMissing), HttpStatus.NOT_FOUND,
                EMessage.RESOURCE_NOT_FOUND, EMessage.RESOURCE_NOT_FOUND.getMessage());
        assertFailure(BaseResponseUtils.responseCore(binding, missing), HttpStatus.NOT_FOUND,
                EMessage.RESOURCE_NOT_FOUND, EMessage.RESOURCE_NOT_FOUND.getMessage());
        assertFailure(BaseResponseUtils.responseCore(binding, HttpStatus.ACCEPTED, missing), HttpStatus.NOT_FOUND,
                EMessage.RESOURCE_NOT_FOUND, EMessage.RESOURCE_NOT_FOUND.getMessage());
        assertFailure(BaseResponseUtils.responseCore(binding, deleteMissing), HttpStatus.NOT_FOUND,
                EMessage.RESOURCE_NOT_FOUND, EMessage.RESOURCE_NOT_FOUND.getMessage());
        assertFailure(BaseResponseUtils.responseCore(binding, HttpStatus.ACCEPTED, deleteMissing), HttpStatus.NOT_FOUND,
                EMessage.RESOURCE_NOT_FOUND, EMessage.RESOURCE_NOT_FOUND.getMessage());
        assertFailure(BaseResponseUtils.responseCore((Supplier<Object>) () -> null), HttpStatus.NOT_FOUND,
                EMessage.RESOURCE_NOT_FOUND, EMessage.RESOURCE_NOT_FOUND.getMessage());
        assertFailure(BaseResponseUtils.customResponse(HttpStatus.OK, HttpStatus.BAD_REQUEST,
                EMessage.SUCCESSFUL, EMessage.BAD_REQUEST, missing), HttpStatus.NOT_FOUND,
                EMessage.RESOURCE_NOT_FOUND, EMessage.RESOURCE_NOT_FOUND.getMessage());
        assertFailure(BaseResponseUtils.customResponse(HttpStatus.OK, HttpStatus.BAD_REQUEST,
                EMessage.SUCCESSFUL, EMessage.BAD_REQUEST, deleteMissing), HttpStatus.NOT_FOUND,
                EMessage.RESOURCE_NOT_FOUND, EMessage.RESOURCE_NOT_FOUND.getMessage());
    }

    @Test
    void recognizedErrorsReturnExplicitPublicMessages() {
        String missing = "Verifica los datos de tu comprobante.";
        String conflict = "Esta solicitud de recarga ya se usó con otros datos.";
        assertFailure(BaseResponseUtils.responseCore((Runnable) () -> {
            throw ResourceNotFoundException.withPublicMessage(missing);
        }), HttpStatus.NOT_FOUND, EMessage.RESOURCE_NOT_FOUND, missing);
        assertFailure(BaseResponseUtils.responseCore((Runnable) () -> {
            throw new ConflictException(conflict);
        }), HttpStatus.CONFLICT, EMessage.CONFLICT, conflict);
        assertFailure(BaseResponseUtils.responseCore((Runnable) () -> {
            throw ResourceNotFoundException.withPublicMessage(" ");
        }), HttpStatus.NOT_FOUND, EMessage.RESOURCE_NOT_FOUND, EMessage.RESOURCE_NOT_FOUND.getMessage());

        var response = BaseResponseUtils.asyncList(() -> CompletableFuture.failedFuture(
                new CompletionException(new ConflictException(conflict)))).join();
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        var body = assertInstanceOf(ResponseStatusDTO.class, response.getBody());
        assertEquals(List.of(conflict), body.errors());
    }

    @Test
    void unexpectedFailuresNeverExposeDiagnosticsOrUseCustomFailureStatus() {
        Supplier<Object> fail = () -> { throw new IllegalStateException("private diagnostic"); };
        Runnable failVoid = () -> { throw new IllegalStateException("private diagnostic"); };
        var binding = new BeanPropertyBindingResult(new Object(), "request");
        assertFailure(BaseResponseUtils.responseCore(failVoid), HttpStatus.INTERNAL_SERVER_ERROR,
                EMessage.INTERNAL_SERVER_ERROR, EMessage.ERROR_GENERIC.getMessage());
        assertFailure(BaseResponseUtils.responseCore(HttpStatus.ACCEPTED, failVoid), HttpStatus.INTERNAL_SERVER_ERROR,
                EMessage.INTERNAL_SERVER_ERROR, EMessage.ERROR_GENERIC.getMessage());
        assertFailure(BaseResponseUtils.responseCore(HttpStatus.ACCEPTED, fail), HttpStatus.INTERNAL_SERVER_ERROR,
                EMessage.INTERNAL_SERVER_ERROR, EMessage.ERROR_GENERIC.getMessage());
        assertFailure(BaseResponseUtils.responseCore(binding, fail), HttpStatus.INTERNAL_SERVER_ERROR,
                EMessage.INTERNAL_SERVER_ERROR, EMessage.ERROR_GENERIC.getMessage());
        assertFailure(BaseResponseUtils.responseCore(binding, HttpStatus.ACCEPTED, fail), HttpStatus.INTERNAL_SERVER_ERROR,
                EMessage.INTERNAL_SERVER_ERROR, EMessage.ERROR_GENERIC.getMessage());
        assertFailure(BaseResponseUtils.responseCore(binding, failVoid), HttpStatus.INTERNAL_SERVER_ERROR,
                EMessage.INTERNAL_SERVER_ERROR, EMessage.ERROR_GENERIC.getMessage());
        assertFailure(BaseResponseUtils.responseCore(binding, HttpStatus.ACCEPTED, failVoid), HttpStatus.INTERNAL_SERVER_ERROR,
                EMessage.INTERNAL_SERVER_ERROR, EMessage.ERROR_GENERIC.getMessage());
        assertFailure(BaseResponseUtils.customResponse(HttpStatus.OK, HttpStatus.BAD_REQUEST,
                EMessage.SUCCESSFUL, EMessage.BAD_REQUEST, fail), HttpStatus.INTERNAL_SERVER_ERROR,
                EMessage.INTERNAL_SERVER_ERROR, EMessage.ERROR_GENERIC.getMessage());
        assertFailure(BaseResponseUtils.customResponse(HttpStatus.OK, HttpStatus.BAD_REQUEST,
                EMessage.SUCCESSFUL, EMessage.BAD_REQUEST, failVoid), HttpStatus.INTERNAL_SERVER_ERROR,
                EMessage.INTERNAL_SERVER_ERROR, EMessage.ERROR_GENERIC.getMessage());
        assertFailure(BaseResponseUtils.customResponse(HttpStatus.OK, EMessage.SUCCESSFUL, fail),
                HttpStatus.INTERNAL_SERVER_ERROR, EMessage.INTERNAL_SERVER_ERROR, EMessage.ERROR_GENERIC.getMessage());
        assertFailure(BaseResponseUtils.customResponse(HttpStatus.OK, EMessage.SUCCESSFUL, failVoid),
                HttpStatus.INTERNAL_SERVER_ERROR, EMessage.INTERNAL_SERVER_ERROR, EMessage.ERROR_GENERIC.getMessage());
    }

    @Test
    void customSuccessStatusAndMessageRemainConfigurable() {
        var response = BaseResponseUtils.customResponse(HttpStatus.ACCEPTED, EMessage.AUTHORIZED,
                (Supplier<String>) () -> "payload");
        assertEquals(HttpStatus.ACCEPTED, response.getStatusCode());
        assertEquals(EMessage.AUTHORIZED, response.getBody().message());
        assertEquals("payload", response.getBody().data());
        assertEquals(HttpStatus.ACCEPTED, BaseResponseUtils.customResponse(
                HttpStatus.ACCEPTED, EMessage.AUTHORIZED, (Runnable) () -> {}).getStatusCode());
    }

    @Test
    void bindingErrorsReturnBadRequestWithoutRunningTheAction() {
        var binding = new BeanPropertyBindingResult(new Object(), "request");
        binding.reject("invalid", "Invalid request");
        var result = BaseResponseUtils.responseCore(binding,
                (Supplier<Object>) () -> { throw new IllegalStateException("action should not run"); });
        assertEquals(HttpStatus.BAD_REQUEST, result.getStatusCode());
        assertEquals(EMessage.ERROR_VALIDATION, result.getBody().message());
        assertEquals(List.of("request: Invalid request"), result.getBody().errors());
    }

    @Test
    void mixedBindingErrorsReturnBadRequestWithoutRunningAction() {
        var binding = new BeanPropertyBindingResult(new Object(), "request");
        binding.addError(new FieldError("request", "name", "Name is required"));
        binding.reject("invalid", "Request is inconsistent");

        var result = BaseResponseUtils.responseCore(binding,
                (Supplier<Object>) () -> { throw new IllegalStateException("action should not run"); });

        assertEquals(HttpStatus.BAD_REQUEST, result.getStatusCode());
        assertEquals(List.of("name: Name is required", "request: Request is inconsistent"),
                result.getBody().errors());
    }

    @Test
    void missingExceptionMessagesDoNotBreakErrorResponses() {
        Runnable fail = () -> { throw new RuntimeException(); };
        var binding = new BeanPropertyBindingResult(new Object(), "request");
        assertFailure(BaseResponseUtils.responseCore(fail), HttpStatus.INTERNAL_SERVER_ERROR,
                EMessage.INTERNAL_SERVER_ERROR, EMessage.ERROR_GENERIC.getMessage());
        assertFailure(BaseResponseUtils.responseCore(binding, fail), HttpStatus.INTERNAL_SERVER_ERROR,
                EMessage.INTERNAL_SERVER_ERROR, EMessage.ERROR_GENERIC.getMessage());
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void unexpectedFailureKeepsItsDiagnosticInServerLogs(CapturedOutput output) {
        var response = BaseResponseUtils.responseCore((Supplier<Object>) () -> {
            throw new IllegalStateException("private diagnostic");
        });
        assertFailure(response, HttpStatus.INTERNAL_SERVER_ERROR, EMessage.INTERNAL_SERVER_ERROR,
                EMessage.ERROR_GENERIC.getMessage());
        assertTrue(output.getOut().contains("REST operation failed"));
        assertTrue(output.getOut().contains("IllegalStateException: private diagnostic"));
    }

    @Test
    void listsKeepTheirHttpContractWithoutSchedulingWork() {
        var list = List.of("item");
        var result = BaseResponseUtils.list(list);
        assertTrue(result.isDone());
        assertSame(list, result.join().getBody());
        assertEquals(HttpStatus.OK, result.join().getStatusCode());
        assertEquals(HttpStatus.NO_CONTENT, BaseResponseUtils.list(List.of()).join().getStatusCode());
        assertEquals(HttpStatus.NO_CONTENT, BaseResponseUtils.list(null).join().getStatusCode());
    }

    @Test
    void asyncErrorsAreReturnedForImmediateAndFutureFailures() {
        var immediate = BaseResponseUtils.asyncList(() -> { throw new RuntimeException("private diagnostic"); }).join();
        var deferred = BaseResponseUtils.asyncList(() ->
                CompletableFuture.failedFuture(new RuntimeException("private diagnostic"))).join();
        assertAsyncFailure(immediate, HttpStatus.INTERNAL_SERVER_ERROR, EMessage.INTERNAL_SERVER_ERROR);
        assertAsyncFailure(deferred, HttpStatus.INTERNAL_SERVER_ERROR, EMessage.INTERNAL_SERVER_ERROR);
        assertAsyncFailure(BaseResponseUtils.asyncList(() -> null).join(),
                HttpStatus.INTERNAL_SERVER_ERROR, EMessage.INTERNAL_SERVER_ERROR);
        assertAsyncFailure(BaseResponseUtils.asyncList(() -> {
            throw new ResourceNotFoundException("private diagnostic");
        }).join(), HttpStatus.NOT_FOUND, EMessage.RESOURCE_NOT_FOUND);
        assertAsyncFailure(BaseResponseUtils.asyncList(() ->
                CompletableFuture.failedFuture(new ResourceNotFoundException("private diagnostic"))).join(),
                HttpStatus.NOT_FOUND, EMessage.RESOURCE_NOT_FOUND);
    }

    @Test
    void explicitMappingUsesCallingThreadAndOrdinaryObjects() {
        Thread caller = Thread.currentThread();
        var result = BaseResponseUtils.mappedList(List.of(1, 2), value -> {
            assertSame(caller, Thread.currentThread());
            return "dto-" + value;
        });
        assertEquals(List.of("dto-1", "dto-2"), result.getBody());
        assertEquals(HttpStatus.NO_CONTENT,
                BaseResponseUtils.mappedList(List.of(), value -> value).getStatusCode());
        assertEquals(HttpStatus.NO_CONTENT,
                BaseResponseUtils.mappedList(null, value -> value).getStatusCode());
        assertThrows(IllegalStateException.class,
                () -> BaseResponseUtils.mappedList(List.of(1), value -> {
                    throw new IllegalStateException("mapping failure");
                }));
    }

    @SuppressWarnings("deprecation")
    @Test
    void legacyMappingRetainsItsFutureAndHttpContract() {
        var result = BaseResponseUtils.listMapped(
                List.of(new SimpleEntity("first"), new SimpleEntity("second")), SimpleResponse.class).join();
        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals(List.of(new SimpleResponse("first"), new SimpleResponse("second")), result.getBody());
        assertEquals(HttpStatus.NO_CONTENT,
                BaseResponseUtils.listMapped(List.<SimpleEntity>of(), SimpleResponse.class).join().getStatusCode());
        assertEquals(HttpStatus.NO_CONTENT,
                BaseResponseUtils.listMapped(null, SimpleResponse.class).join().getStatusCode());
    }

    private static void assertAsyncFailure(ResponseEntity<?> response, HttpStatus status, EMessage message) {
        assertEquals(status, response.getStatusCode());
        assertTrue(response.getBody() instanceof ResponseStatusDTO<?>);
        var body = (ResponseStatusDTO<?>) response.getBody();
        assertFalse(body.isSuccess());
        assertEquals(message, body.message());
        assertEquals(List.of(message == EMessage.RESOURCE_NOT_FOUND
                ? EMessage.RESOURCE_NOT_FOUND.getMessage() : EMessage.ERROR_GENERIC.getMessage()), body.errors());
        assertFalse(MapperObject.toJson(body).contains("private diagnostic"));
    }

    private static void assertFailure(ResponseEntity<? extends ResponseStatusDTO<?>> response,
                                      HttpStatus status, EMessage message, String publicError) {
        assertEquals(status, response.getStatusCode());
        assertNotNull(response.getBody());
        assertFalse(response.getBody().isSuccess());
        assertEquals(message, response.getBody().message());
        assertEquals(List.of(publicError), response.getBody().errors());
        assertFalse(MapperObject.toJson(response.getBody()).contains("private diagnostic"));
    }
}

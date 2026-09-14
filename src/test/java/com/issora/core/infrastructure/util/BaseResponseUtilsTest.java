package com.issora.core.infrastructure.util;

import com.issora.core.infrastructure.dto.response.ResponseStatusDTO;
import com.issora.core.infrastructure.mapper.MapperObject;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BeanPropertyBindingResult;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import static org.junit.jupiter.api.Assertions.*;

class BaseResponseUtilsTest {
    @Test
    void legacySuccessAndFailureContractsRemainStable() {
        var success = BaseResponseUtils.responseCore((Supplier<Object>) () -> "payload");
        assertEquals(HttpStatus.OK, success.getStatusCode());
        assertEquals("{\"isSuccess\":true,\"message\":\"Successful operation\",\"errors\":null,\"data\":\"payload\"}",
                MapperObject.toJson(success.getBody()));
        var failure = BaseResponseUtils.responseCore((Supplier<Object>) () -> {
            throw new IllegalStateException("legacy message");
        });
        assertEquals(HttpStatus.NOT_FOUND, failure.getStatusCode());
        assertEquals(List.of("legacy message"), failure.getBody().errors());
        var binding = new BeanPropertyBindingResult(new Object(), "request");
        assertEquals(HttpStatus.CREATED,
                BaseResponseUtils.responseCore(binding, (Supplier<Object>) () -> "created").getStatusCode());
    }

    @Test
    void missingExceptionMessagesDoNotBreakErrorResponses() {
        Runnable fail = () -> { throw new RuntimeException(); };
        var binding = new BeanPropertyBindingResult(new Object(), "request");
        assertEquals(HttpStatus.NOT_FOUND, BaseResponseUtils.responseCore(fail).getStatusCode());
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, BaseResponseUtils.responseCore(binding, fail).getStatusCode());
        var custom = BaseResponseUtils.customResponse(HttpStatus.OK, HttpStatus.BAD_REQUEST,
                EMessage.SUCCESSFUL, EMessage.BAD_REQUEST, fail);
        assertEquals(List.of(EMessage.ERROR_GENERIC.getMessage()), custom.getBody().errors());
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
        var immediate = BaseResponseUtils.asyncList(() -> { throw new RuntimeException(); }).join();
        var deferred = BaseResponseUtils.asyncList(() ->
                CompletableFuture.failedFuture(new RuntimeException())).join();
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, immediate.getStatusCode());
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, deferred.getStatusCode());
        assertFalse(((ResponseStatusDTO) immediate.getBody()).errors().isEmpty());
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR,
                BaseResponseUtils.asyncList(() -> null).join().getStatusCode());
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
        assertThrows(IllegalStateException.class,
                () -> BaseResponseUtils.mappedList(List.of(1), value -> {
                    throw new IllegalStateException("mapping failure");
                }));
    }
}

package com.issora.core.rest;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

class RestCollectionResponsesTest {

    @Test
    void createsTheResourceOnceAndUsesTheValidationCodeOnlyForValidationErrors() {
        var calls = new AtomicInteger();
        var response = RestResponses.create(binding(), "INVALID_PRODUCT", () -> calls.incrementAndGet());

        assertEquals(1, calls.get());
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(new RestResponse<>(true, "Successful operation", null, null, 1), response.getBody());
    }

    @Test
    void returnsOrderedValidationErrorsWithoutRunningTheAction() {
        var binding = binding();
        binding.addError(new FieldError("product", "name", "Required."));
        binding.reject("unsupported", "Unsupported combination.");
        var response = RestResponses.create(binding, "INVALID_PRODUCT", () -> fail("Creation must not run"));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(new RestResponse<>(false, "Validation failed", "INVALID_PRODUCT",
                List.of("name: Required.", "product: Unsupported combination."), null), response.getBody());
    }

    @Test
    void supportsValidationWithoutACode() {
        var binding = binding();
        binding.reject("unsupported", "Unsupported combination.");

        assertNull(RestResponses.create(binding, () -> fail("Creation must not run")).getBody().code());
    }

    @Test
    void executeReturnsValidationErrorsWithoutRunningTheAction() {
        var binding = binding();
        binding.addError(new FieldError("product", "name", "Required."));
        binding.reject("unsupported", "Unsupported combination.");

        var response = RestResponses.execute(binding, HttpStatus.OK, () -> fail("Action must not run"));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(new RestResponse<>(false, "Validation failed", null,
                List.of("name: Required.", "product: Unsupported combination."), null), response.getBody());
    }

    @Test
    void executeRunsValidActionOnceWithTheRequestedStatus() {
        var calls = new AtomicInteger();

        var response = RestResponses.execute(binding(), HttpStatus.ACCEPTED, calls::incrementAndGet);

        assertEquals(1, calls.get());
        assertEquals(HttpStatus.ACCEPTED, response.getStatusCode());
        assertEquals(new RestResponse<>(true, "Successful operation", null, null, 1), response.getBody());
    }

    @Test
    void executeUsesTheOptionalCodeOnlyForValidationFailures() {
        var invalid = binding();
        invalid.reject("unsupported", "Unsupported combination.");

        var failure = RestResponses.execute(invalid, "INVALID_PRODUCT", HttpStatus.OK,
                () -> fail("Action must not run"));
        var success = RestResponses.execute(binding(), "INVALID_PRODUCT", HttpStatus.OK, () -> 1);

        assertEquals("INVALID_PRODUCT", failure.getBody().code());
        assertNull(success.getBody().code());
        assertThrows(IllegalArgumentException.class,
                () -> RestResponses.execute(binding(), " ", HttpStatus.OK, () -> fail("Action must not run")));
    }

    @Test
    void rejectsABlankValidationCode() {
        assertThrows(IllegalArgumentException.class,
                () -> RestResponses.create(binding(), " ", () -> fail("Creation must not run")));
    }

    @Test
    void treatsNullCreationAndListResultsAsUnexpectedFailures() {
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR,
                RestResponses.create(binding(), () -> null).getStatusCode());
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, RestResponses.getAll(() -> null).getStatusCode());
    }

    @Test
    void preservesTheSuccessStatusAndPayloadSelectedForAnAction() {
        var response = RestResponses.execute(HttpStatus.ACCEPTED, () -> "queued");

        assertEquals(HttpStatus.ACCEPTED, response.getStatusCode());
        assertEquals("queued", response.getBody().data());
    }

    @ParameterizedTest
    @NullSource
    @EnumSource(value = HttpStatus.class,
            names = {"NO_CONTENT", "RESET_CONTENT", "MOVED_PERMANENTLY", "BAD_REQUEST", "INTERNAL_SERVER_ERROR"})
    void rejectsStatusesThatCannotRepresentSuccessWithABody(HttpStatus status) {
        assertThrows(IllegalArgumentException.class,
                () -> RestResponses.execute(status, () -> fail("Action must not run")));
        assertThrows(IllegalArgumentException.class,
                () -> RestResponses.execute(binding(), status, () -> fail("Action must not run")));
    }

    private BeanPropertyBindingResult binding() {
        return new BeanPropertyBindingResult(new Object(), "product");
    }
}

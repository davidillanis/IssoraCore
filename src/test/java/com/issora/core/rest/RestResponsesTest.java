package com.issora.core.rest;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.issora.core.domain.exception.ConflictException;
import com.issora.core.domain.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(OutputCaptureExtension.class)
class RestResponsesTest {

    private final ObjectMapper mapper = new ObjectMapper()
            .setSerializationInclusion(JsonInclude.Include.NON_NULL);

    @Test
    void returnsTheResourceAndRunsTheQueryOnce() throws JsonProcessingException {
        var calls = new AtomicInteger();
        var response = RestResponses.get(() -> {
            calls.incrementAndGet();
            return Optional.of(Map.of("id", 17));
        });

        assertEquals(1, calls.get());
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertJson("""
                {"isSuccess":true,"message":"Successful operation","errors":null,"data":{"id":17}}
                """, response);
    }

    @Test
    void returnsNotFoundForAnEmptyOptional() {
        assertFailure(HttpStatus.NOT_FOUND, "Resource not found", List.of("Resource not found"),
                RestResponses.get(Optional::empty));
    }

    @Test
    void publishesOnlyTheExplicitPublicDetailForKnownNotFoundExceptions() {
        assertFailure(HttpStatus.NOT_FOUND, "Resource not found", List.of("Resource not found"),
                RestResponses.get(() -> {
                    throw new ResourceNotFoundException("Customer", "private diagnostic");
                }));
        assertFailure(HttpStatus.NOT_FOUND, "Resource not found", List.of("Check the receipt."),
                RestResponses.get(() -> {
                    throw ResourceNotFoundException.withPublicMessage("Check the receipt.");
                }));
    }

    @Test
    void returnsThePublicDetailForAKnownConflict() {
        assertFailure(HttpStatus.CONFLICT, "Conflict", List.of("The order is already closed."),
                RestResponses.get(() -> {
                    throw new ConflictException("The order is already closed.");
                }));
    }

    @Test
    void publishesTheApplicationStatusCodeAndOrderedDetails() throws JsonProcessingException {
        HttpStatusCode status = HttpStatusCode.valueOf(499);
        var response = RestResponses.get(() -> {
            throw PublicRestException.of(status, "Invalid fields", List.of("Fix name.", "Fix email."),
                    "INVALID_FIELDS");
        });

        assertEquals(status, response.getStatusCode());
        assertJson("""
                {"isSuccess":false,"message":"Invalid fields","code":"INVALID_FIELDS",
                 "errors":["Fix name.","Fix email."],"data":null}
                """, response);
    }

    @Test
    void publishesAMessageOnlyErrorWithEmptyDetailsAndNoCode() {
        assertFailure(HttpStatus.FORBIDDEN, "This item is restricted.", List.of(),
                RestResponses.get(() -> {
                    throw PublicRestException.of(HttpStatus.FORBIDDEN, "This item is restricted.", List.of());
                }));
    }

    @Test
    void publishesTheDefaultSpanishMessageWithoutChangingDetailsOrCode() {
        assertFailure(HttpStatus.CONFLICT, "Conflicto", List.of("El pedido ya fue entregado."),
                RestResponses.get(() -> {
                    throw PublicRestException.of(HttpStatus.CONFLICT, List.of("El pedido ya fue entregado."));
                }));
        assertFailure(HttpStatus.UNAUTHORIZED, "No autenticado", List.of(),
                RestResponses.get(() -> {
                    throw PublicRestException.of(HttpStatus.UNAUTHORIZED, List.of());
                }));
    }

    @Test
    void serializesSuccessWithNullErrorsAndOmitsCodeForCreateListAndExecute()
            throws JsonProcessingException {
        var binding = new BeanPropertyBindingResult(new Object(), "product");
        assertJson("""
                {"isSuccess":true,"message":"Successful operation","errors":null,"data":{"id":17}}
                """, RestResponses.create(binding, "INVALID_PRODUCT", () -> Map.of("id", 17)));
        assertJson("""
                {"isSuccess":true,"message":"Successful operation","errors":null,"data":[]}
                """, RestResponses.getAll(List::of));
        assertJson("""
                {"isSuccess":true,"message":"Successful operation","errors":null,"data":["first","second"]}
                """, RestResponses.getAll(() -> List.of("first", "second")));
        assertJson("""
                {"isSuccess":true,"message":"Successful operation","errors":null,"data":"queued"}
                """, RestResponses.execute(HttpStatus.ACCEPTED, () -> "queued"));
        assertJson("""
                {"isSuccess":true,"message":"Successful operation","errors":null,"data":null}
                """, RestResponses.execute(HttpStatus.OK, () -> null));
        assertJson("""
                {"isSuccess":true,"message":"Successful operation","errors":null,"data":null}
                """, RestResponses.execute(binding, HttpStatus.ACCEPTED, () -> null));
    }

    @Test
    void serializesValidationErrorsWithAndWithoutCode() throws JsonProcessingException {
        var binding = new BeanPropertyBindingResult(new Object(), "product");
        binding.addError(new FieldError("product", "name", "Required."));
        binding.reject("invalid", "Unsupported combination.");

        assertJson("""
                {"isSuccess":false,"message":"Validation failed","code":"INVALID_PRODUCT",
                 "errors":["name: Required.","product: Unsupported combination."],"data":null}
                """, RestResponses.create(binding, "INVALID_PRODUCT", () -> null));
        assertJson("""
                {"isSuccess":false,"message":"Validation failed",
                 "errors":["name: Required.","product: Unsupported combination."],"data":null}
                """, RestResponses.execute(binding, HttpStatus.OK, () -> null));
    }

    @Test
    void serializesEmptyErrorsForMessageOnlyFailuresAndNonNullErrorsForUnexpectedFailures()
            throws JsonProcessingException {
        assertJson("""
                {"isSuccess":false,"message":"Restricted","errors":[],"data":null}
                """, RestResponses.execute(HttpStatus.OK, () -> {
            throw PublicRestException.of(HttpStatus.FORBIDDEN, "Restricted", List.of());
        }));
        assertJson("""
                {"isSuccess":false,"message":"Internal server error",
                 "errors":["An error has occurred"],"data":null}
                """, RestResponses.create(new BeanPropertyBindingResult(new Object(), "product"), () -> null));
        assertJson("""
                {"isSuccess":false,"message":"Internal server error",
                 "errors":["An error has occurred"],"data":null}
                """, RestResponses.getAll(() -> null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"unexpected", "null result", "Spring status"})
    void logsUnexpectedFailuresAndReturnsOnlyTheGenericError(String scenario, CapturedOutput output) {
        Supplier<Optional<String>> query = switch (scenario) {
            case "unexpected" -> () -> { throw new IllegalStateException("private diagnostic"); };
            case "null result" -> () -> null;
            case "Spring status" -> () -> {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "private diagnostic");
            };
            default -> throw new AssertionError(scenario);
        };
        var calls = new AtomicInteger();
        var response = RestResponses.get(() -> {
            calls.incrementAndGet();
            return query.get();
        });

        assertEquals(1, calls.get());
        assertFailure(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error", List.of("An error has occurred"),
                response);
        assertTrue(output.getOut().contains("REST lookup failed"));
        assertTrue(output.getOut().contains(scenario.equals("null result")
                ? "REST lookup returned a null Optional" : "private diagnostic"));
    }

    private void assertFailure(HttpStatus status, String message, List<String> errors,
                               ResponseEntity<? extends RestResponse<?>> response) {
        assertEquals(status, response.getStatusCode());
        JsonNode body = assertDoesNotThrow(() -> mapper.readTree(mapper.writeValueAsString(response.getBody())));
        assertFalse(body.required("isSuccess").booleanValue());
        assertEquals(message, body.required("message").textValue());
        assertEquals(mapper.valueToTree(errors), body.required("errors"));
        assertTrue(body.required("data").isNull());
        assertFalse(body.has("code"));
    }

    private void assertJson(String expected, ResponseEntity<? extends RestResponse<?>> response)
            throws JsonProcessingException {
        assertEquals(mapper.readTree(expected), mapper.readTree(mapper.writeValueAsString(response.getBody())));
    }
}

package com.issora.core.infrastructure.dto.response;

import com.issora.core.infrastructure.util.EMessage;
import org.junit.jupiter.api.Test;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResponseStatusDTOTest {

    private record Dummy(String name) {
    }

    @Test
    void ofBuildsResponseWithData() {
        ResponseStatusDTO response = ResponseStatusDTO.of(true, EMessage.SUCCESSFUL, null, "data");

        assertTrue(response.isSuccess());
        assertEquals(EMessage.SUCCESSFUL, response.message());
        assertNull(response.errors());
        assertEquals("data", response.data());
    }

    @Test
    void fromBindingResultCollectsFieldErrors() {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Dummy(null), "dummy");
        bindingResult.addError(new FieldError("dummy", "name", "must not be blank"));

        ResponseStatusDTO response = ResponseStatusDTO.fromBindingResult(bindingResult, EMessage.ERROR_VALIDATION);

        assertFalse(response.isSuccess());
        assertEquals(EMessage.ERROR_VALIDATION, response.message());
        assertEquals(List.of("name: must not be blank"), response.errors());
        assertNull(response.data());
    }

    @Test
    void fromBindingResultCollectsOnlyGlobalErrors() {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Dummy(null), "dummy");
        bindingResult.addError(new ObjectError("dummy", "values must match"));

        ResponseStatusDTO<?> response = ResponseStatusDTO.fromBindingResult(
                bindingResult, EMessage.ERROR_VALIDATION);

        assertFalse(response.isSuccess());
        assertEquals(List.of("dummy: values must match"), response.errors());
        assertNull(response.data());
    }

    @Test
    void fromBindingResultPreservesMixedErrorOrderAndFieldFormat() {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Dummy(null), "dummy");
        bindingResult.addError(new FieldError("dummy", "name", "must not be blank"));
        bindingResult.addError(new ObjectError("dummy", "values must match"));
        bindingResult.addError(new FieldError("dummy", "name", "must be unique"));

        ResponseStatusDTO<?> response = ResponseStatusDTO.fromBindingResult(
                bindingResult, EMessage.ERROR_VALIDATION);

        assertEquals(List.of("name: must not be blank", "dummy: values must match",
                "name: must be unique"), response.errors());
    }

    @Test
    void fromBindingResultKeepsNullMessagesAsBefore() {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Dummy(null), "dummy");
        bindingResult.addError(new FieldError("dummy", "name", null));
        bindingResult.addError(new ObjectError("dummy", (String) null));

        assertEquals(List.of("name: null", "dummy: null"),
                ResponseStatusDTO.fromBindingResult(bindingResult, EMessage.ERROR_VALIDATION).errors());
    }
}

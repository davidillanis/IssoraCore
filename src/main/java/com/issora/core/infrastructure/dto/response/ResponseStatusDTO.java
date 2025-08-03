package com.issora.core.infrastructure.dto.response;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.issora.core.infrastructure.util.EMessage;
import org.springframework.validation.BindingResult;

import java.util.List;
import java.util.stream.Collectors;

@JsonPropertyOrder({"isSuccess", "message", "errors", "data"})
public record ResponseStatusDTO(
        boolean isSuccess,
        EMessage message,
        List<String> errors,
        Object data
) {

    public static ResponseStatusDTO fromBindingResult(BindingResult bindingResult, EMessage message) {
        List<String> errors = bindingResult.getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.toList());
        return new ResponseStatusDTO(false, message, errors, null);
    }

    public static ResponseStatusDTO of(boolean isSuccess, EMessage message, List<String> errors) {
        return new ResponseStatusDTO(isSuccess, message, errors, null);
    }

    public static ResponseStatusDTO of(boolean isSuccess, EMessage message, List<String> errors, Object data) {
        return new ResponseStatusDTO(isSuccess, message, errors, data);
    }
}
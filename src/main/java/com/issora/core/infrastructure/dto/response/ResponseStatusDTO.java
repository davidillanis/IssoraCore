package com.issora.core.infrastructure.dto.response;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.issora.core.infrastructure.util.EMessage;
import org.springframework.validation.BindingResult;

import java.util.List;

@JsonPropertyOrder({"isSuccess", "message", "errors", "data"})
public record ResponseStatusDTO<T>(
        boolean isSuccess,
        EMessage message,
        List<String> errors,
        T data
) {

    public static <T> ResponseStatusDTO<T> fromBindingResult(BindingResult bindingResult, EMessage message) {
        List<String> errors = bindingResult.getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .toList();
        return new ResponseStatusDTO<>(false, message, errors, null);
    }

    public static <T> ResponseStatusDTO<T> of(boolean isSuccess, EMessage message, List<String> errors) {
        return new ResponseStatusDTO<>(isSuccess, message, errors, null);
    }

    public static <T> ResponseStatusDTO<T> of(boolean isSuccess, EMessage message, List<String> errors, T data) {
        return new ResponseStatusDTO<>(isSuccess, message, errors, data);
    }
}
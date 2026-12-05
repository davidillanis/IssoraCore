package com.issora.core.rest;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.util.List;

/** Body returned by the REST response helpers. */
@JsonInclude(JsonInclude.Include.ALWAYS)
@JsonPropertyOrder({"isSuccess", "message", "code", "errors", "data"})
public record RestResponse<T>(
        boolean isSuccess,
        String message,
        @JsonInclude(JsonInclude.Include.NON_NULL) String code,
        List<String> errors,
        T data
) {
}

package com.issora.core.rest;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.util.List;

/**
 * Body returned by the REST response helpers.
 * Successful responses have {@code errors == null}; failures have a non-null
 * (possibly empty) list of errors and {@code data == null}. A null code is
 * omitted from JSON; a supplied code is an application-defined stable identifier.
 * The factories enforce these conventions; direct construction remains supported.
 */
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

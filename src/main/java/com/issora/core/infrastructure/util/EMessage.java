package com.issora.core.infrastructure.util;

import com.fasterxml.jackson.annotation.JsonValue;

public enum EMessage {
    ERROR_VALIDATION("Validation failed"),
    SUCCESSFUL("Successful operation"),
    INTERNAL_SERVER_ERROR("Internal server error"),
    RESOURCE_NOT_FOUND("Resource not found"),
    BAD_REQUEST("Bad request"),
    UNAUTHORIZED("Not Unauthorized"),
    AUTHORIZED("Authorization successful"),
    UNAUTHENTICATED("Not authenticated"),
    AUTHENTICATED("Authenticated successfully"),
    UNSUPPORTED_REVERSAL("Unsupported reversal operation"),
    ERROR_GENERIC("An error has occurred"),
    CONFLICT("Conflict");

    private final String value;

    EMessage(String value) {
        this.value = value;
    }

    @JsonValue
    public String getMessage() {
        return value;
    }
}

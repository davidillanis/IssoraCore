package com.issora.core.domain.exception;

import java.io.Serial;

/** An expected conflict whose message is intended for API clients. */
public class ConflictException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public ConflictException(String publicMessage) {
        super(publicMessage);
    }
}

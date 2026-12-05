package com.issora.core.rest;

import org.springframework.http.HttpStatusCode;

import java.io.Serial;
import java.util.List;

/** A client error whose message, details and optional code are safe to publish. */
public final class PublicRestException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    private final HttpStatusCode status;
    private final List<String> details;
    private final String code;

    private PublicRestException(HttpStatusCode status, String message, List<String> details, String code) {
        super(message);
        if (status == null || !status.is4xxClientError()) {
            throw new IllegalArgumentException("Public REST errors require a 4xx status");
        }
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Public REST errors require a non-blank message");
        }
        if (details == null || details.stream().anyMatch(detail -> detail == null || detail.isBlank())) {
            throw new IllegalArgumentException("Public REST error details must be a list of non-blank messages");
        }
        if (code != null && code.isBlank()) {
            throw new IllegalArgumentException("A public REST error code must not be blank");
        }
        this.status = status;
        this.details = List.copyOf(details);
        this.code = code;
    }

    /** Creates a public error without a code. Use an empty list when the message is sufficient. */
    public static PublicRestException of(HttpStatusCode status, String message, List<String> details) {
        return of(status, message, details, null);
    }

    /** Creates a public error, keeping the supplied code and detail order. */
    public static PublicRestException of(HttpStatusCode status, String message, List<String> details, String code) {
        return new PublicRestException(status, message, details, code);
    }

    public HttpStatusCode getStatus() {
        return status;
    }

    public List<String> getDetails() {
        return details;
    }

    public String getCode() {
        return code;
    }
}

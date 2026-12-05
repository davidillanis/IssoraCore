package com.issora.core.domain.exception;

import java.io.Serial;

public class ResourceNotFoundException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    private final String resourceName;
    private final Object resourceId;
    private final String publicMessage;

    public ResourceNotFoundException(String resourceName, Object resourceId) {
        super(String.format("%s not found with id: %s", resourceName, resourceId));
        this.resourceName = resourceName;
        this.resourceId = resourceId;
        this.publicMessage = null;
    }

    public ResourceNotFoundException(String message) {
        this(message, null);
    }

    private ResourceNotFoundException(String message, String publicMessage) {
        super(message);
        this.resourceName = null;
        this.resourceId = null;
        this.publicMessage = publicMessage;
    }

    public ResourceNotFoundException() {
        this("Resource not found");
    }

    /** Creates a not-found error with a message intended for API clients. */
    public static ResourceNotFoundException withPublicMessage(String message) {
        return new ResourceNotFoundException(message, message);
    }

    public String getPublicMessage() {
        return publicMessage;
    }

    public String getResourceName() { return resourceName; }
    public Object getResourceId() { return resourceId; }
}
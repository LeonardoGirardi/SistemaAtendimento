package com.girardi.helpdesk.exception;

import java.util.UUID;

/** No such record. Surfaces as HTTP 404. */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }

    public static ResourceNotFoundException of(String what, UUID id) {
        return new ResourceNotFoundException(what + " " + id + " not found");
    }
}

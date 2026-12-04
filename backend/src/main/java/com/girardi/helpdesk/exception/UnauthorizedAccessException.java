package com.girardi.helpdesk.exception;

/** Caller is authenticated but not allowed to touch this resource. Surfaces as HTTP 403. */
public class UnauthorizedAccessException extends RuntimeException {
    public UnauthorizedAccessException(String message) {
        super(message);
    }
}

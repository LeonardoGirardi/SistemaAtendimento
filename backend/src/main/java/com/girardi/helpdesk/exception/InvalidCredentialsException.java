package com.girardi.helpdesk.exception;

/** Username/password did not match. Surfaces as HTTP 401. */
public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException(String message) {
        super(message);
    }
}

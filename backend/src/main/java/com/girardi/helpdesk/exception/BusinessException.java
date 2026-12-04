package com.girardi.helpdesk.exception;

/** A rule of the domain was violated. Surfaces as HTTP 400. */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }
}

package com.girardi.helpdesk.web.dto;

import java.time.Instant;
import java.util.Map;

/** Uniform error body for every failed request. */
public record ApiError(
        Instant timestamp, int status, String error, String message, String path, Map<String, String> fieldErrors) {

    public static ApiError of(int status, String error, String message, String path) {
        return new ApiError(Instant.now(), status, error, message, path, null);
    }

    public static ApiError validation(String path, Map<String, String> fieldErrors) {
        return new ApiError(
                Instant.now(), 400, "Bad Request", "Validation failed", path, fieldErrors);
    }
}

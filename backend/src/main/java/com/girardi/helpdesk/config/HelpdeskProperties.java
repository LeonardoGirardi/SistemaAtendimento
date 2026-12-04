package com.girardi.helpdesk.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Typed binding for the {@code helpdesk.*} configuration tree, so none of these
 * values are read from scattered {@code @Value} annotations.
 */
@ConfigurationProperties(prefix = "helpdesk")
public record HelpdeskProperties(Jwt jwt, Admin admin, Cors cors, boolean demoData) {

    /**
     * @param secret base64-encoded HMAC-SHA256 key
     */
    public record Jwt(String secret, long expirationMinutes, String issuer) {}

    /** Bootstrap support account, created on first start if absent. */
    public record Admin(String username, String email, String password) {}

    public record Cors(String allowedOrigins) {
        public String[] origins() {
            return allowedOrigins == null || allowedOrigins.isBlank()
                    ? new String[0]
                    : allowedOrigins.split("\\s*,\\s*");
        }
    }
}

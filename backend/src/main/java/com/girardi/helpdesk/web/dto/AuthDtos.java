package com.girardi.helpdesk.web.dto;

import com.girardi.helpdesk.domain.User;
import com.girardi.helpdesk.domain.enums.AccountType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

/** Request and response payloads for registration, login and identity. */
public final class AuthDtos {

    private AuthDtos() {}

    /**
     * Client self-signup. There is deliberately no {@code accountType} field: the
     * service always assigns {@code CLIENT}, so this endpoint cannot create an admin.
     */
    public record RegisterRequest(
            @NotBlank
            @Size(min = 3, max = 60)
            @Pattern(
                    regexp = "^[A-Za-z0-9._-]+$",
                    message = "may contain only letters, digits, dot, underscore and hyphen")
            String username,
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(min = 8, max = 72, message = "must be between 8 and 72 characters")
            String password) {}

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {}

    public record LoginResponse(String accessToken, String tokenType, Instant expiresAt, UserResponse user) {
        public static LoginResponse of(String token, Instant expiresAt, User user) {
            return new LoginResponse(token, "Bearer", expiresAt, UserResponse.from(user));
        }
    }

    /** Public view of an account. Never carries the password hash. */
    public record UserResponse(
            UUID id, String username, String email, AccountType accountType, boolean active, Instant createdAt) {

        public static UserResponse from(User user) {
            return new UserResponse(
                    user.getId(),
                    user.getUsername(),
                    user.getEmail(),
                    user.getAccountType(),
                    user.isActive(),
                    user.getCreatedAt());
        }
    }
}

package com.girardi.helpdesk.security;

import com.girardi.helpdesk.domain.User;
import com.girardi.helpdesk.exception.UnauthorizedAccessException;
import com.girardi.helpdesk.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Resolves the authenticated principal to the domain {@link User} the services
 * expect, so controllers never deal with tokens directly.
 */
@Service
public class CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public User require(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new UnauthorizedAccessException("Not authenticated");
        }
        return userRepository
                .findByUsername(authentication.getName())
                .orElseThrow(() -> new UnauthorizedAccessException("Authenticated user no longer exists"));
    }
}

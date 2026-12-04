package com.girardi.helpdesk.service;

import com.girardi.helpdesk.domain.User;
import com.girardi.helpdesk.domain.enums.AccountType;
import com.girardi.helpdesk.exception.BusinessException;
import com.girardi.helpdesk.exception.ResourceNotFoundException;
import com.girardi.helpdesk.repository.UserRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Account registration and lookup.
 *
 * <p>Ported from the desktop {@code UserService}, with two changes: dependencies
 * arrive by constructor instead of {@code new UserDao()}, and login is no longer
 * here — Spring Security's authentication manager owns it.
 */
@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Self-service client signup. The account type is forced to {@code CLIENT} and
     * is never taken from the request, so the endpoint cannot mint an admin.
     */
    @Transactional
    public User register(String username, String email, String rawPassword) {
        if (userRepository.existsByUsername(username)) {
            throw new BusinessException("Username already exists in the system");
        }
        if (userRepository.existsByEmail(email)) {
            throw new BusinessException("Email already registered");
        }

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setAccountType(AccountType.CLIENT);
        // The desktop version never set this, so every account was persisted inactive.
        user.setActive(true);
        return userRepository.save(user);
    }

    public User findByUsername(String username) {
        return userRepository
                .findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User " + username + " not found"));
    }

    public User findById(UUID id) {
        return userRepository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("User", id));
    }

    /** Replaces {@code getAllClients}, backing the admin client-list screen. */
    public List<User> findAllClients() {
        return userRepository.findByAccountTypeOrderByUsernameAsc(AccountType.CLIENT);
    }
}

package com.girardi.helpdesk.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.girardi.helpdesk.domain.User;
import com.girardi.helpdesk.domain.enums.AccountType;
import com.girardi.helpdesk.exception.BusinessException;
import com.girardi.helpdesk.exception.ResourceNotFoundException;
import com.girardi.helpdesk.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock private UserRepository userRepository;

    @org.mockito.Spy private PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @InjectMocks private UserService userService;

    @Test
    @DisplayName("registration always produces a CLIENT, never an admin")
    void registrationForcesClientRole() {
        when(userRepository.existsByUsername("alice")).thenReturn(false);
        when(userRepository.existsByEmail("alice@test.io")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        User created = userService.register("alice", "alice@test.io", "Password123");

        assertThat(created.getAccountType()).isEqualTo(AccountType.CLIENT);
    }

    @Test
    @DisplayName("the account is stored active; the desktop version left every user inactive")
    void registrationActivatesAccount() {
        when(userRepository.existsByUsername("alice")).thenReturn(false);
        when(userRepository.existsByEmail("alice@test.io")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        assertThat(userService.register("alice", "alice@test.io", "Password123").isActive())
                .isTrue();
    }

    @Test
    @DisplayName("the password is hashed, never stored as given")
    void passwordIsHashed() {
        when(userRepository.existsByUsername("alice")).thenReturn(false);
        when(userRepository.existsByEmail("alice@test.io")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        User created = userService.register("alice", "alice@test.io", "Password123");

        assertThat(created.getPassword()).isNotEqualTo("Password123").startsWith("$2");
        assertThat(passwordEncoder.matches("Password123", created.getPassword())).isTrue();
    }

    @Test
    @DisplayName("a taken username is rejected before anything is written")
    void duplicateUsernameRejected() {
        when(userRepository.existsByUsername("alice")).thenReturn(true);

        assertThatThrownBy(() -> userService.register("alice", "alice@test.io", "Password123"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Username already exists");

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("a taken email is rejected")
    void duplicateEmailRejected() {
        when(userRepository.existsByUsername("alice2")).thenReturn(false);
        when(userRepository.existsByEmail("alice@test.io")).thenReturn(true);

        assertThatThrownBy(() -> userService.register("alice2", "alice@test.io", "Password123"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Email already registered");

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("an unknown username raises not-found instead of returning an empty Optional")
    void unknownUsernameRaises() {
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.findByUsername("ghost"))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}

package com.girardi.helpdesk.web.controller;

import com.girardi.helpdesk.domain.User;
import com.girardi.helpdesk.exception.InvalidCredentialsException;
import com.girardi.helpdesk.security.CurrentUserService;
import com.girardi.helpdesk.security.TokenService;
import com.girardi.helpdesk.service.UserService;
import com.girardi.helpdesk.web.dto.AuthDtos.LoginRequest;
import com.girardi.helpdesk.web.dto.AuthDtos.LoginResponse;
import com.girardi.helpdesk.web.dto.AuthDtos.RegisterRequest;
import com.girardi.helpdesk.web.dto.AuthDtos.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Authentication", description = "Registration, login and current identity")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;
    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;
    private final CurrentUserService currentUserService;

    public AuthController(
            UserService userService,
            AuthenticationManager authenticationManager,
            TokenService tokenService,
            CurrentUserService currentUserService) {
        this.userService = userService;
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
        this.currentUserService = currentUserService;
    }

    @Operation(summary = "Register a new client account")
    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        User created = userService.register(request.username(), request.email(), request.password());
        return ResponseEntity.status(HttpStatus.CREATED).body(UserResponse.from(created));
    }

    @Operation(summary = "Exchange username and password for a bearer token")
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        } catch (AuthenticationException e) {
            // One message for every failure, so the response cannot be used to
            // discover which usernames exist.
            throw new InvalidCredentialsException("Invalid username or password");
        }

        User user = userService.findByUsername(request.username());
        TokenService.Token token = tokenService.issue(user);
        return LoginResponse.of(token.value(), token.expiresAt(), user);
    }

    @Operation(summary = "Describe the account behind the current token")
    @GetMapping("/me")
    public UserResponse me(Authentication authentication) {
        return UserResponse.from(currentUserService.require(authentication));
    }
}

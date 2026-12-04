package com.girardi.helpdesk.web.controller;

import com.girardi.helpdesk.service.UserService;
import com.girardi.helpdesk.web.dto.AuthDtos.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Users", description = "Account administration")
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    /** Backs the admin client-list screen. Restricted to ADMIN in SecurityConfig. */
    @Operation(summary = "List client accounts (agents only)")
    @GetMapping("/clients")
    public List<UserResponse> clients() {
        return userService.findAllClients().stream().map(UserResponse::from).toList();
    }
}

package com.promptshield.controller;

import com.promptshield.dto.UpdateProfileRequest;
import com.promptshield.dto.UserResponse;
import com.promptshield.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    /** "me" endpoints always use the identity from the verified token, never an id from the client. */
    @GetMapping("/me")
    public UserResponse me(Authentication auth) {
        return userService.getProfile(auth.getName());
    }

    @PutMapping("/me")
    public UserResponse update(Authentication auth, @Valid @RequestBody UpdateProfileRequest req) {
        return userService.updateProfile(auth.getName(), req);
    }
}

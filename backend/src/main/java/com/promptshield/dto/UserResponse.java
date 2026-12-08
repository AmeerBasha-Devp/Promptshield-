package com.promptshield.dto;

import com.promptshield.entity.User;

import java.time.Instant;
import java.util.UUID;

/** What the API returns about a user. Never includes the password hash. */
public record UserResponse(UUID id, String name, String email, String role, Instant createdAt) {

    public static UserResponse from(User u) {
        return new UserResponse(u.getId(), u.getName(), u.getEmail(), u.getRole().name(), u.getCreatedAt());
    }
}

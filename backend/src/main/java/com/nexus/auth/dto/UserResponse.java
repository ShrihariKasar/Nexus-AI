package com.nexus.auth.dto;

import com.nexus.user.entity.UserStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String fullName,
        String email,
        UserStatus status,
        boolean isActive,
        List<String> roles,
        Instant createdAt
) {
}

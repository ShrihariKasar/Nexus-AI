package com.nexus.team.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class TeamDto {

    private TeamDto() {
    }

    public record InviteMemberRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Valid email address is required")
            @Size(max = 320)
            String email,
            @NotBlank(message = "Role is required")
            String role
    ) {
    }

    public record UpdateRoleRequest(
            @NotBlank(message = "Role is required")
            String role
    ) {
    }

    public record TeamMemberResponse(
            UUID id,
            String fullName,
            String email,
            String role,
            Instant joinedAt,
            String avatarUrl
    ) {
    }
}

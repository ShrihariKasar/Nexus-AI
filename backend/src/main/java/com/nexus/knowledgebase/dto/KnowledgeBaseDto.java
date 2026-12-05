package com.nexus.knowledgebase.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class KnowledgeBaseDto {

    private KnowledgeBaseDto() {
    }

    public record CreateRequest(
            @NotBlank(message = "Knowledge base name is required")
            @Size(min = 2, max = 255, message = "Name must be between 2 and 255 characters")
            String name,

            @Size(max = 2000, message = "Description must not exceed 2000 characters")
            String description
    ) {
    }

    public record UpdateRequest(
            @Size(min = 2, max = 255, message = "Name must be between 2 and 255 characters")
            String name,

            @Size(max = 2000, message = "Description must not exceed 2000 characters")
            String description
    ) {
    }

    public record Response(
            UUID id,
            String name,
            String description,
            int documentCount,
            Instant createdAt,
            Instant updatedAt
    ) {
    }
}

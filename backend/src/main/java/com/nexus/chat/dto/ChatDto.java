package com.nexus.chat.dto;

import com.nexus.chat.entity.ChatMessageRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class ChatDto {

    private ChatDto() {
    }

    public record CreateConversationRequest(
            @Size(max = 255, message = "Title must not exceed 255 characters")
            String title,
            UUID knowledgeBaseId
    ) {
    }

    public record RenameConversationRequest(
            @NotBlank(message = "Conversation title is required")
            @Size(max = 255, message = "Title must not exceed 255 characters")
            String title
    ) {
    }

    public record SendMessageRequest(
            @NotBlank(message = "Message content is required")
            @Size(max = 8000, message = "Message content must not exceed 8000 characters")
            String content,
            UUID knowledgeBaseId
    ) {
    }

    public record ConversationResponse(
            UUID id,
            String title,
            UUID knowledgeBaseId,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record SourceReference(
            UUID documentId,
            String documentName,
            UUID chunkId,
            Integer pageNumber,
            String excerpt,
            Double relevanceScore
    ) {
    }

    public record ChatMessageResponse(
            UUID id,
            UUID conversationId,
            ChatMessageRole role,
            String content,
            List<SourceReference> sources,
            Instant createdAt
    ) {
    }

    public record DeleteAllConversationsResponse(
            int deletedCount
    ) {
    }
}

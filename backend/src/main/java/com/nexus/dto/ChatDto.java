package com.nexus.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class ChatDto {

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateConversationRequest {
        @NotNull(message = "Knowledge base ID is required")
        private UUID knowledgeBaseId;
        private String initialMessage;
        private String title;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SendMessageRequest {
        @NotBlank(message = "Message content is required")
        private String message;
        @Builder.Default
        private int topK = 5;
        @Builder.Default
        private double similarityThreshold = 0.50;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ConversationResponse {
        private UUID id;
        private UUID workspaceId;
        private UUID knowledgeBaseId;
        private String knowledgeBaseName;
        private String title;
        private long messageCount;
        private Instant createdAt;
        private Instant updatedAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Citation {
        private UUID documentId;
        private String documentTitle;
        private Integer pageNumber;
        private String sectionTitle;
        private String excerpt;
        private Double similarityScore;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MessageResponse {
        private UUID id;
        private UUID conversationId;
        private String senderType; // USER, ASSISTANT, SYSTEM
        private String content;
        private int promptTokens;
        private int completionTokens;
        private List<Citation> citations;
        private Instant createdAt;
    }
}

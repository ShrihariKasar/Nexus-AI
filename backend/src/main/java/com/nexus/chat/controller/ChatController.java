package com.nexus.chat.controller;

import com.nexus.chat.dto.ChatDto;
import com.nexus.chat.service.ChatService;
import com.nexus.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping({"/api/v1/chat/conversations", "/api/v1/conversations"})
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "AI Chat", description = "Conversation and RAG chat message endpoints")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping
    @Operation(summary = "List user conversations")
    public ResponseEntity<ApiResponse<List<ChatDto.ConversationResponse>>> listConversations() {
        return ResponseEntity.ok(ApiResponse.ok(chatService.listConversations()));
    }

    @PostMapping
    @Operation(summary = "Create a new conversation")
    public ResponseEntity<ApiResponse<ChatDto.ConversationResponse>> createConversation(
            @Valid @RequestBody(required = false) ChatDto.CreateConversationRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(chatService.createConversation(request)));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Rename a conversation")
    public ResponseEntity<ApiResponse<ChatDto.ConversationResponse>> renameConversation(
            @PathVariable UUID id,
            @Valid @RequestBody ChatDto.RenameConversationRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(chatService.renameConversation(id, request)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a conversation")
    public ResponseEntity<Void> deleteConversation(@PathVariable UUID id) {
        chatService.deleteConversation(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    @Operation(summary = "Delete all conversations owned by the authenticated user in the active tenant")
    public ResponseEntity<ApiResponse<ChatDto.DeleteAllConversationsResponse>> deleteAllConversations() {
        int deletedCount = chatService.deleteAllConversations();
        return ResponseEntity.ok(ApiResponse.ok(new ChatDto.DeleteAllConversationsResponse(deletedCount)));
    }

    @GetMapping("/{id}/messages")
    @Operation(summary = "List messages in a conversation")
    public ResponseEntity<ApiResponse<List<ChatDto.ChatMessageResponse>>> listMessages(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(chatService.listMessages(id)));
    }

    @PostMapping("/{id}/messages")
    @Operation(summary = "Send a message in a conversation")
    public ResponseEntity<ApiResponse<ChatDto.ChatMessageResponse>> sendMessage(
            @PathVariable UUID id,
            @Valid @RequestBody ChatDto.SendMessageRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(chatService.sendMessage(id, request)));
    }

    @PostMapping(value = "/{id}/messages/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Send a message in a conversation and stream AI response via SSE")
    public SseEmitter streamMessage(
            @PathVariable UUID id,
            @Valid @RequestBody ChatDto.SendMessageRequest request
    ) {
        return chatService.streamMessage(id, request);
    }
}

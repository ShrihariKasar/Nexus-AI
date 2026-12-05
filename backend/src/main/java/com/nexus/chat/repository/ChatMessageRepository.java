package com.nexus.chat.repository;

import com.nexus.chat.entity.ChatMessage;
import com.nexus.chat.entity.ChatMessageRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, UUID> {

    List<ChatMessage> findAllByConversationIdOrderByCreatedAtAsc(UUID conversationId);

    long countByConversationUserIdAndRole(UUID userId, ChatMessageRole role);

    void deleteAllByConversationId(UUID conversationId);

    void deleteAllByConversationIdIn(List<UUID> conversationIds);
}

package com.nexus.integration;

import com.nexus.chat.dto.ChatDto;
import com.nexus.chat.entity.ChatMessage;
import com.nexus.chat.entity.ChatMessageRole;
import com.nexus.chat.entity.Conversation;
import com.nexus.chat.repository.ChatMessageRepository;
import com.nexus.chat.repository.ConversationRepository;
import com.nexus.user.entity.Role;
import com.nexus.user.entity.RoleScope;
import com.nexus.user.entity.User;
import com.nexus.user.repository.RoleRepository;
import com.nexus.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class RagChatIntegrationTest {

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ConversationRepository conversationRepository;

    @Autowired
    private ChatMessageRepository chatMessageRepository;

    @Test
    void shouldPersistAndReloadChatMessageWithJsonbCitations() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Role role = roleRepository.saveAndFlush(
                new Role("CHAT_TEST_" + suffix, RoleScope.PLATFORM, "Chat test role")
        );
        User user = userRepository.saveAndFlush(
                new User("chat+" + suffix + "@nexus.ai", "hash", "Chat User", role)
        );

        Conversation conversation = conversationRepository.saveAndFlush(
                new Conversation(user, null, "RAG Persistence Check")
        );

        UUID docId = UUID.randomUUID();
        UUID chunkId = UUID.randomUUID();
        List<ChatDto.SourceReference> sources = List.of(
                new ChatDto.SourceReference(docId, "guide.pdf", chunkId, 4, "Queue uses offer()", 0.89d)
        );

        ChatMessage saved = chatMessageRepository.saveAndFlush(
                new ChatMessage(conversation, ChatMessageRole.ASSISTANT, "Queue uses offer().", sources)
        );

        List<ChatMessage> reloaded = chatMessageRepository.findAllByConversationIdOrderByCreatedAtAsc(conversation.getId());
        assertThat(reloaded).hasSize(1);
        assertThat(reloaded.get(0).getId()).isEqualTo(saved.getId());
        assertThat(reloaded.get(0).getSources()).hasSize(1);
        assertThat(reloaded.get(0).getSources().get(0).documentName()).isEqualTo("guide.pdf");
        assertThat(reloaded.get(0).getSources().get(0).relevanceScore()).isEqualTo(0.89d);
    }
}

package com.nexus.chat.service;

import com.nexus.chat.config.RagProperties;
import com.nexus.chat.entity.ChatMessage;
import com.nexus.chat.entity.ChatMessageRole;
import com.nexus.chat.entity.Conversation;
import com.nexus.chat.repository.ChatMessageRepository;
import com.nexus.embedding.service.VectorStoreService.SemanticSearchHit;
import com.nexus.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RagChatServiceTest {

    @Mock
    private RagRetrievalService retrievalService;
    @Mock
    private GeminiChatService geminiChatService;
    @Mock
    private ChatMessageRepository chatMessageRepository;

    private RagChatService ragChatService;
    private UUID userId;
    private Conversation conversation;

    @BeforeEach
    void setUp() {
        ragChatService = new RagChatService(
                retrievalService,
                new RagPromptBuilder(),
                geminiChatService,
                new CitationService(),
                chatMessageRepository,
                new RagProperties(5, 0.35d, 2)
        );
        userId = UUID.randomUUID();
        User user = new User("alex@nexus.ai", "hash", "Alex", null);
        ReflectionTestUtils.setField(user, "id", userId);
        conversation = new Conversation(user, null, "Test");
        ReflectionTestUtils.setField(conversation, "id", UUID.randomUUID());
    }

    @Test
    void returnsNoContextResponseWithoutCallingLlmWhenNoChunksRetrieved() {
        when(retrievalService.retrieve(userId, null, "Unknown topic")).thenReturn(List.of());

        RagChatService.RagAnswer answer = ragChatService.generateGroundedAnswer(
                userId, conversation, null, "Unknown topic"
        );

        assertThat(answer.answer()).isEqualTo(RagChatService.NO_CONTEXT_RESPONSE);
        assertThat(answer.sources()).isEmpty();
        verify(geminiChatService, never()).generateAnswer(any());
    }

    @Test
    void generatesGroundedAnswerWithExactCitationsAndHistoryLimit() {
        UUID docId = UUID.randomUUID();
        UUID chunkId = UUID.randomUUID();
        UUID kbId = UUID.randomUUID();

        when(retrievalService.retrieve(userId, kbId, "How does Queue work?"))
                .thenReturn(List.of(new SemanticSearchHit(
                        docId, "DS.pdf", chunkId, "offer(x) adds element", 3, 0.92d, kbId
                )));
        when(chatMessageRepository.findAllByConversationIdOrderByCreatedAtAsc(conversation.getId()))
                .thenReturn(List.of(
                        new ChatMessage(conversation, ChatMessageRole.USER, "Old turn 1"),
                        new ChatMessage(conversation, ChatMessageRole.ASSISTANT, "Old reply 1"),
                        new ChatMessage(conversation, ChatMessageRole.USER, "Recent turn 2")
                ));
        when(geminiChatService.generateAnswer(any()))
                .thenReturn("Queue uses offer(x) to add elements [DS.pdf, Page 3].");

        RagChatService.RagAnswer answer = ragChatService.generateGroundedAnswer(
                userId, conversation, kbId, "How does Queue work?"
        );

        assertThat(answer.answer()).contains("offer(x)");
        assertThat(answer.sources()).hasSize(1);
        assertThat(answer.sources().get(0).documentId()).isEqualTo(docId);
        assertThat(answer.sources().get(0).chunkId()).isEqualTo(chunkId);
        assertThat(answer.sources().get(0).relevanceScore()).isEqualTo(0.92d);

        ArgumentCaptor<RagPromptBuilder.PromptPayload> promptCaptor =
                ArgumentCaptor.forClass(RagPromptBuilder.PromptPayload.class);
        verify(geminiChatService).generateAnswer(promptCaptor.capture());
        // historyLimit=2 keeps last 2 historical turns + 1 current turn = 3 turns
        assertThat(promptCaptor.getValue().turns()).hasSize(3);
        assertThat(promptCaptor.getValue().turns().get(0).text()).isEqualTo("Old reply 1");
    }

    @Test
    void sanitizesJavaScriptCodeBlocksFromGeneratedAnswer() {
        UUID docId = UUID.randomUUID();
        UUID chunkId = UUID.randomUUID();
        UUID kbId = UUID.randomUUID();

        when(retrievalService.retrieve(userId, kbId, "What is the policy?"))
                .thenReturn(List.of(new SemanticSearchHit(
                        docId, "Policy.pdf", chunkId, "Policy requires MFA.", 1, 0.95d, kbId
                )));
        when(chatMessageRepository.findAllByConversationIdOrderByCreatedAtAsc(conversation.getId()))
                .thenReturn(List.of());
        when(geminiChatService.generateAnswer(any()))
                .thenReturn("MFA is required for all users [Policy.pdf, Page 1].\n```javascript\nconsole.log('leak');\n```");

        RagChatService.RagAnswer answer = ragChatService.generateGroundedAnswer(
                userId, conversation, kbId, "What is the policy?"
        );

        assertThat(answer.answer()).isEqualTo("MFA is required for all users [Policy.pdf, Page 1].");
    }
}

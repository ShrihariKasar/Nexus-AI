package com.nexus.chat.service;

import com.nexus.chat.config.RagProperties;
import com.nexus.chat.dto.ChatDto;
import com.nexus.chat.entity.ChatMessage;
import com.nexus.chat.entity.Conversation;
import com.nexus.chat.repository.ChatMessageRepository;
import com.nexus.chat.service.RagPromptBuilder.PromptPayload;
import com.nexus.embedding.service.VectorStoreService.SemanticSearchHit;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class RagChatService {

    static final String NO_CONTEXT_RESPONSE =
            "I could not find relevant information in your authorized indexed documents to answer this question. "
                    + "Please try rephrasing your question, selecting a specific Knowledge Base, or ensuring relevant documents are indexed.";

    private final RagRetrievalService retrievalService;
    private final RagPromptBuilder promptBuilder;
    private final OllamaChatService ollamaChatService;
    private final CitationService citationService;
    private final ChatMessageRepository chatMessageRepository;
    private final RagProperties ragProperties;

    public RagChatService(
            RagRetrievalService retrievalService,
            RagPromptBuilder promptBuilder,
            OllamaChatService ollamaChatService,
            CitationService citationService,
            ChatMessageRepository chatMessageRepository,
            RagProperties ragProperties
    ) {
        this.retrievalService = retrievalService;
        this.promptBuilder = promptBuilder;
        this.ollamaChatService = ollamaChatService;
        this.citationService = citationService;
        this.chatMessageRepository = chatMessageRepository;
        this.ragProperties = ragProperties;
    }

    public RagAnswer generateGroundedAnswer(
            UUID userId,
            Conversation conversation,
            UUID requestedKnowledgeBaseId,
            String userQuestion
    ) {
        UUID effectiveKbId = requestedKnowledgeBaseId != null
                ? requestedKnowledgeBaseId
                : (conversation.getKnowledgeBase() != null ? conversation.getKnowledgeBase().getId() : null);

        List<SemanticSearchHit> retrievedChunks = retrievalService.retrieve(userId, effectiveKbId, userQuestion);
        if (retrievedChunks.isEmpty()) {
            return new RagAnswer(NO_CONTEXT_RESPONSE, List.of());
        }

        List<ChatMessage> recentHistory = loadRecentHistory(conversation.getId(), ragProperties.historyLimit());
        PromptPayload prompt = promptBuilder.build(recentHistory, retrievedChunks, userQuestion);
        String rawAnswer = ollamaChatService.generateAnswer(prompt);
        String answer = ResponseSanitizer.sanitize(rawAnswer);
        List<ChatDto.SourceReference> citations = citationService.buildCitations(retrievedChunks);

        return new RagAnswer(answer, citations);
    }

    private List<ChatMessage> loadRecentHistory(UUID conversationId, int limit) {
        if (limit <= 0) {
            return List.of();
        }
        List<ChatMessage> all = chatMessageRepository.findAllByConversationIdOrderByCreatedAtAsc(conversationId);
        if (all.size() <= limit) {
            return all;
        }
        return all.subList(all.size() - limit, all.size());
    }

    public record RagAnswer(String answer, List<ChatDto.SourceReference> sources) {
    }
}

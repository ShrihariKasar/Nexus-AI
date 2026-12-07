package com.nexus.chat.service;

import com.nexus.analytics.entity.AnalyticsEventStatus;
import com.nexus.analytics.entity.AnalyticsEventType;
import com.nexus.analytics.service.AnalyticsEventService;
import com.nexus.chat.config.RagProperties;
import com.nexus.chat.dto.ChatDto;
import com.nexus.chat.entity.ChatMessage;
import com.nexus.chat.entity.ChatMessageRole;
import com.nexus.chat.entity.Conversation;
import com.nexus.chat.repository.ChatMessageRepository;
import com.nexus.chat.repository.ConversationRepository;
import com.nexus.common.exception.ForbiddenException;
import com.nexus.common.exception.NexusException;
import com.nexus.common.exception.ResourceNotFoundException;
import com.nexus.common.exception.UnauthorizedException;
import com.nexus.common.util.CorrelationIdUtil;
import com.nexus.embedding.exception.QuotaExceededException;
import com.nexus.embedding.service.VectorStoreService.SemanticSearchHit;
import com.nexus.knowledgebase.entity.KnowledgeBase;
import com.nexus.organization.entity.MembershipStatus;
import com.nexus.organization.repository.OrganizationMemberRepository;
import com.nexus.security.NexusUserPrincipal;
import com.nexus.security.TenantContext;
import com.nexus.user.entity.User;
import com.nexus.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);
    private static final String DEFAULT_CONVERSATION_TITLE = "New Conversation";

    private final ConversationRepository conversationRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final UserRepository userRepository;
    private final OrganizationMemberRepository organizationMemberRepository;
    private final RagRetrievalService ragRetrievalService;
    private final RagChatService ragChatService;
    private final RagPromptBuilder promptBuilder;
    private final GeminiChatService geminiChatService;
    private final CitationService citationService;
    private final RagProperties ragProperties;
    private final TransactionTemplate transactionTemplate;
    private final ExecutorService streamExecutor = Executors.newCachedThreadPool();
    private AnalyticsEventService analyticsEventService;

    @Autowired(required = false)
    public void setAnalyticsEventService(AnalyticsEventService analyticsEventService) {
        this.analyticsEventService = analyticsEventService;
    }

    @Autowired
    public ChatService(
            ConversationRepository conversationRepository,
            ChatMessageRepository chatMessageRepository,
            UserRepository userRepository,
            OrganizationMemberRepository organizationMemberRepository,
            RagRetrievalService ragRetrievalService,
            RagChatService ragChatService,
            RagPromptBuilder promptBuilder,
            GeminiChatService geminiChatService,
            CitationService citationService,
            RagProperties ragProperties,
            TransactionTemplate transactionTemplate
    ) {
        this.conversationRepository = conversationRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.userRepository = userRepository;
        this.organizationMemberRepository = organizationMemberRepository;
        this.ragRetrievalService = ragRetrievalService;
        this.ragChatService = ragChatService;
        this.promptBuilder = promptBuilder;
        this.geminiChatService = geminiChatService;
        this.citationService = citationService;
        this.ragProperties = ragProperties;
        this.transactionTemplate = transactionTemplate;
    }

    @Transactional(readOnly = true)
    public List<ChatDto.ConversationResponse> listConversations() {
        User currentUser = requireAuthenticatedUser();
        return conversationRepository.findAllByUserIdOrderByUpdatedAtDesc(currentUser.getId())
                .stream()
                .map(ChatService::toConversationResponse)
                .toList();
    }

    @Transactional
    public ChatDto.ConversationResponse createConversation(ChatDto.CreateConversationRequest request) {
        User currentUser = requireAuthenticatedUser();

        String title = (request != null && request.title() != null && !request.title().isBlank())
                ? request.title().trim()
                : DEFAULT_CONVERSATION_TITLE;

        KnowledgeBase kb = null;
        if (request != null && request.knowledgeBaseId() != null) {
            kb = ragRetrievalService.requireAuthorizedKnowledgeBase(
                    request.knowledgeBaseId(),
                    currentUser.getId(),
                    TenantContext.getOrganizationId().orElse(null)
            );
        }

        Conversation conversation = new Conversation(currentUser, kb, title);
        conversation = conversationRepository.save(conversation);
        return toConversationResponse(conversation);
    }

    @Transactional
    public ChatDto.ConversationResponse renameConversation(
            UUID conversationId,
            ChatDto.RenameConversationRequest request
    ) {
        User currentUser = requireAuthenticatedUser();
        Conversation conversation = requireAuthorizedConversation(conversationId, currentUser.getId());
        conversation.updateTitle(request.title().trim());
        conversation = conversationRepository.save(conversation);
        return toConversationResponse(conversation);
    }

    @Transactional
    public void deleteConversation(UUID conversationId) {
        User currentUser = requireAuthenticatedUser();
        Conversation conversation = requireAuthorizedConversation(conversationId, currentUser.getId());
        chatMessageRepository.deleteAllByConversationId(conversation.getId());
        conversationRepository.delete(conversation);
    }

    @Transactional
    public int deleteAllConversations() {
        User currentUser = requireAuthenticatedUser();
        UUID tenantOrgId = TenantContext.getOrganizationId().orElse(null);
        if (tenantOrgId != null && !organizationMemberRepository.existsByOrganizationIdAndUserIdAndStatus(
                tenantOrgId, currentUser.getId(), MembershipStatus.ACTIVE)) {
            throw new ForbiddenException("User is not an active member of active tenant organization");
        }

        List<Conversation> owned = conversationRepository.findAllByUserIdOrderByUpdatedAtDesc(currentUser.getId());
        List<Conversation> authorized = owned.stream()
                .filter(conv -> isAuthorizedInTenant(conv, currentUser.getId(), tenantOrgId))
                .toList();

        if (authorized.isEmpty()) {
            return 0;
        }

        List<UUID> ids = authorized.stream().map(Conversation::getId).toList();
        chatMessageRepository.deleteAllByConversationIdIn(ids);
        conversationRepository.deleteAll(authorized);
        return authorized.size();
    }

    @Transactional(readOnly = true)
    public List<ChatDto.ChatMessageResponse> listMessages(UUID conversationId) {
        User currentUser = requireAuthenticatedUser();
        Conversation conversation = requireAuthorizedConversation(conversationId, currentUser.getId());

        return chatMessageRepository.findAllByConversationIdOrderByCreatedAtAsc(conversation.getId())
                .stream()
                .map(ChatService::toMessageResponse)
                .toList();
    }

    @Transactional
    public ChatDto.ChatMessageResponse sendMessage(UUID conversationId, ChatDto.SendMessageRequest request) {
        User currentUser = requireAuthenticatedUser();
        Conversation conversation = requireAuthorizedConversation(conversationId, currentUser.getId());

        String userContent = request.content().trim();
        UUID effectiveKbId = request.knowledgeBaseId() != null
                ? request.knowledgeBaseId()
                : (conversation.getKnowledgeBase() != null ? conversation.getKnowledgeBase().getId() : null);
        UUID tenantOrgId = TenantContext.getOrganizationId().orElse(null);
        long startNanos = System.nanoTime();

        try {
            RagChatService.RagAnswer ragAnswer = ragChatService.generateGroundedAnswer(
                    currentUser.getId(),
                    conversation,
                    request.knowledgeBaseId(),
                    userContent
            );

            ChatMessage assistantMessage = persistConversationTurn(
                    conversation.getId(), userContent, ragAnswer.answer(), ragAnswer.sources()
            );
            recordChatEvent(tenantOrgId, effectiveKbId, currentUser.getId(),
                    AnalyticsEventType.CHAT_COMPLETED, AnalyticsEventStatus.SUCCESS,
                    (System.nanoTime() - startNanos) / 1_000_000L, ragAnswer.sources().size());
            return toMessageResponse(assistantMessage);
        } catch (QuotaExceededException ex) {
            recordChatEvent(tenantOrgId, effectiveKbId, currentUser.getId(),
                    AnalyticsEventType.CHAT_QUOTA_EXCEEDED, AnalyticsEventStatus.QUOTA_EXCEEDED,
                    (System.nanoTime() - startNanos) / 1_000_000L, null);
            throw ex;
        } catch (RuntimeException ex) {
            recordChatEvent(tenantOrgId, effectiveKbId, currentUser.getId(),
                    AnalyticsEventType.CHAT_FAILED, AnalyticsEventStatus.FAILED,
                    (System.nanoTime() - startNanos) / 1_000_000L, null);
            throw ex;
        }
    }

    public SseEmitter streamMessage(UUID conversationId, ChatDto.SendMessageRequest request) {
        User currentUser = requireAuthenticatedUser();
        Conversation conversation = requireAuthorizedConversation(conversationId, currentUser.getId());
        UUID userId = currentUser.getId();
        UUID tenantOrgId = TenantContext.getOrganizationId().orElse(null);
        String userContent = request.content().trim();
        UUID effectiveKbId = request.knowledgeBaseId() != null
                ? request.knowledgeBaseId()
                : (conversation.getKnowledgeBase() != null ? conversation.getKnowledgeBase().getId() : null);

        SseEmitter emitter = new SseEmitter(120_000L);
        AtomicBoolean cancelled = new AtomicBoolean(false);
        emitter.onCompletion(() -> cancelled.set(true));
        emitter.onTimeout(() -> {
            cancelled.set(true);
            emitter.complete();
        });
        emitter.onError(ex -> cancelled.set(true));

        String corrId = CorrelationIdUtil.currentOrNone();

        streamExecutor.execute(() -> {
            TenantContext.setOrganizationId(tenantOrgId);
            long startNanos = System.nanoTime();
            try {
                sendSseEvent(emitter, "start", Map.of(
                        "conversationId", conversationId.toString(),
                        "stage", "retrieving"
                ), cancelled);

                List<SemanticSearchHit> retrievedChunks =
                        ragRetrievalService.retrieve(userId, effectiveKbId, userContent);
                if (cancelled.get()) {
                    return;
                }

                if (retrievedChunks.isEmpty()) {
                    sendSseEvent(emitter, "token", Map.of("text", RagChatService.NO_CONTEXT_RESPONSE), cancelled);
                    sendSseEvent(emitter, "citation", Map.of("sources", List.of()), cancelled);
                    ChatDto.ChatMessageResponse saved = transactionTemplate.execute(status ->
                            toMessageResponse(persistConversationTurn(
                                    conversationId, userContent, RagChatService.NO_CONTEXT_RESPONSE, List.of()
                            ))
                    );
                    recordChatEventWithCorr(tenantOrgId, effectiveKbId, userId,
                            AnalyticsEventType.CHAT_COMPLETED, AnalyticsEventStatus.SUCCESS,
                            (System.nanoTime() - startNanos) / 1_000_000L, 0, corrId);
                    sendSseEvent(emitter, "complete", saved, cancelled);
                    emitter.complete();
                    return;
                }

                sendSseEvent(emitter, "start", Map.of(
                        "conversationId", conversationId.toString(),
                        "stage", "analyzing"
                ), cancelled);

                List<ChatMessage> recentHistory = transactionTemplate.execute(status -> {
                    int limit = ragProperties.historyLimit();
                    if (limit <= 0) {
                        return List.<ChatMessage>of();
                    }
                    List<ChatMessage> all = chatMessageRepository.findAllByConversationIdOrderByCreatedAtAsc(conversationId);
                    return all.size() <= limit ? all : all.subList(all.size() - limit, all.size());
                });

                RagPromptBuilder.PromptPayload prompt = promptBuilder.build(
                        recentHistory != null ? recentHistory : List.of(),
                        retrievedChunks,
                        userContent
                );
                List<ChatDto.SourceReference> citations = citationService.buildCitations(retrievedChunks);

                if (cancelled.get()) {
                    return;
                }

                sendSseEvent(emitter, "start", Map.of(
                        "conversationId", conversationId.toString(),
                        "stage", "generating"
                ), cancelled);

                ResponseSanitizer.StreamingFilter streamingFilter = new ResponseSanitizer.StreamingFilter(
                        token -> sendSseEvent(emitter, "token", Map.of("text", token), cancelled)
                );
                String rawAnswer = geminiChatService.streamAnswer(
                        prompt,
                        streamingFilter::accept,
                        cancelled::get
                );
                streamingFilter.flush();
                String fullAnswer = ResponseSanitizer.sanitize(rawAnswer);

                if (cancelled.get()) {
                    return;
                }

                sendSseEvent(emitter, "start", Map.of(
                        "conversationId", conversationId.toString(),
                        "stage", "finalizing"
                ), cancelled);
                sendSseEvent(emitter, "citation", Map.of("sources", citations), cancelled);

                ChatDto.ChatMessageResponse saved = transactionTemplate.execute(status ->
                        toMessageResponse(persistConversationTurn(
                                conversationId, userContent, fullAnswer, citations
                        ))
                );
                recordChatEventWithCorr(tenantOrgId, effectiveKbId, userId,
                        AnalyticsEventType.CHAT_COMPLETED, AnalyticsEventStatus.SUCCESS,
                        (System.nanoTime() - startNanos) / 1_000_000L, citations.size(), corrId);
                sendSseEvent(emitter, "complete", saved, cancelled);
                emitter.complete();
            } catch (NexusException ex) {
                log.warn("SSE chat error [code={}]: {}", ex.getErrorCode().getCode(), ex.getMessage());
                boolean isQuota = ex instanceof QuotaExceededException;
                recordChatEventWithCorr(tenantOrgId, effectiveKbId, userId,
                        isQuota ? AnalyticsEventType.CHAT_QUOTA_EXCEEDED : AnalyticsEventType.CHAT_FAILED,
                        isQuota ? AnalyticsEventStatus.QUOTA_EXCEEDED : AnalyticsEventStatus.FAILED,
                        (System.nanoTime() - startNanos) / 1_000_000L, null, corrId);
                sendSseEvent(emitter, "error", Map.of(
                        "code", ex.getErrorCode().getCode(),
                        "message", ex.getMessage()
                ), cancelled);
                emitter.complete();
            } catch (Exception ex) {
                log.error("Unexpected SSE chat error for conversation {}", conversationId, ex);
                recordChatEventWithCorr(tenantOrgId, effectiveKbId, userId,
                        AnalyticsEventType.CHAT_FAILED, AnalyticsEventStatus.FAILED,
                        (System.nanoTime() - startNanos) / 1_000_000L, null, corrId);
                sendSseEvent(emitter, "error", Map.of(
                        "code", "NX-5000",
                        "message", "An unexpected error occurred while generating the response."
                ), cancelled);
                emitter.complete();
            } finally {
                TenantContext.clear();
            }
        });

        return emitter;
    }

    private void recordChatEvent(
            UUID orgId,
            UUID kbId,
            UUID userId,
            AnalyticsEventType type,
            AnalyticsEventStatus status,
            long durationMs,
            Integer resultCount
    ) {
        recordChatEventWithCorr(orgId, kbId, userId, type, status, durationMs, resultCount,
                CorrelationIdUtil.currentOrNone());
    }

    private void recordChatEventWithCorr(
            UUID orgId,
            UUID kbId,
            UUID userId,
            AnalyticsEventType type,
            AnalyticsEventStatus status,
            long durationMs,
            Integer resultCount,
            String corrId
    ) {
        if (analyticsEventService != null) {
            analyticsEventService.record(
                    orgId, null, kbId, userId, type, status, durationMs, resultCount, corrId, null
            );
        }
    }

    private ChatMessage persistConversationTurn(
            UUID conversationId,
            String userContent,
            String assistantContent,
            List<ChatDto.SourceReference> sources
    ) {
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation", conversationId));

        ChatMessage userMessage = new ChatMessage(conversation, ChatMessageRole.USER, userContent);
        chatMessageRepository.save(userMessage);

        if (DEFAULT_CONVERSATION_TITLE.equals(conversation.getTitle())) {
            String derivedTitle = userContent.length() > 60
                    ? userContent.substring(0, 57) + "..."
                    : userContent;
            conversation.updateTitle(derivedTitle);
        } else {
            conversation.touch();
        }
        conversationRepository.save(conversation);

        ChatMessage assistantMessage = new ChatMessage(
                conversation,
                ChatMessageRole.ASSISTANT,
                assistantContent,
                sources
        );
        return chatMessageRepository.save(assistantMessage);
    }

    private static void sendSseEvent(
            SseEmitter emitter,
            String eventName,
            Object data,
            AtomicBoolean cancelled
    ) {
        if (cancelled.get()) {
            return;
        }
        try {
            emitter.send(SseEmitter.event()
                    .name(eventName)
                    .data(data, MediaType.APPLICATION_JSON));
        } catch (IOException | IllegalStateException ex) {
            cancelled.set(true);
        }
    }

    private Conversation requireAuthorizedConversation(UUID conversationId, UUID userId) {
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation", conversationId));
        if (!conversation.getUser().getId().equals(userId)) {
            throw new ForbiddenException("Access denied to conversation");
        }
        UUID tenantOrgId = TenantContext.getOrganizationId().orElse(null);
        if (tenantOrgId != null && !organizationMemberRepository.existsByOrganizationIdAndUserIdAndStatus(
                tenantOrgId, userId, MembershipStatus.ACTIVE)) {
            throw new ForbiddenException("User is not an active member of active tenant organization");
        }
        if (conversation.getKnowledgeBase() != null) {
            ragRetrievalService.requireAuthorizedKnowledgeBase(
                    conversation.getKnowledgeBase().getId(),
                    userId,
                    tenantOrgId
            );
        }
        return conversation;
    }

    private boolean isAuthorizedInTenant(Conversation conv, UUID userId, UUID tenantOrgId) {
        if (conv.getKnowledgeBase() == null) {
            return true;
        }
        try {
            ragRetrievalService.requireAuthorizedKnowledgeBase(
                    conv.getKnowledgeBase().getId(),
                    userId,
                    tenantOrgId
            );
            return true;
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private User requireAuthenticatedUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof NexusUserPrincipal principal)) {
            throw new UnauthorizedException("Authentication required");
        }
        return userRepository.findById(principal.getUserId())
                .orElseThrow(() -> new UnauthorizedException("Authenticated user not found"));
    }

    private static ChatDto.ConversationResponse toConversationResponse(Conversation c) {
        return new ChatDto.ConversationResponse(
                c.getId(),
                c.getTitle(),
                c.getKnowledgeBase() != null ? c.getKnowledgeBase().getId() : null,
                c.getCreatedAt(),
                c.getUpdatedAt()
        );
    }

    private static ChatDto.ChatMessageResponse toMessageResponse(ChatMessage m) {
        return new ChatDto.ChatMessageResponse(
                m.getId(),
                m.getConversation().getId(),
                m.getRole(),
                m.getContent(),
                m.getSources() != null ? m.getSources() : List.of(),
                m.getCreatedAt()
        );
    }
}

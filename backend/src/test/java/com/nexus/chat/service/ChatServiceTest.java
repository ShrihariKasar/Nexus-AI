package com.nexus.chat.service;

import com.nexus.chat.config.RagProperties;
import com.nexus.chat.entity.Conversation;
import com.nexus.chat.repository.ChatMessageRepository;
import com.nexus.chat.repository.ConversationRepository;
import com.nexus.common.exception.ForbiddenException;
import com.nexus.knowledgebase.entity.KnowledgeBase;
import com.nexus.organization.entity.MembershipStatus;
import com.nexus.organization.entity.Organization;
import com.nexus.organization.repository.OrganizationMemberRepository;
import com.nexus.security.NexusUserPrincipal;
import com.nexus.security.TenantContext;
import com.nexus.user.entity.User;
import com.nexus.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock
    private ConversationRepository conversationRepository;
    @Mock
    private ChatMessageRepository chatMessageRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private OrganizationMemberRepository organizationMemberRepository;
    @Mock
    private RagRetrievalService ragRetrievalService;
    @Mock
    private RagChatService ragChatService;
    @Mock
    private GeminiChatService geminiChatService;
    @Mock
    private TransactionTemplate transactionTemplate;

    private ChatService chatService;
    private UUID userId;
    private User currentUser;

    @BeforeEach
    void setUp() {
        chatService = new ChatService(
                conversationRepository,
                chatMessageRepository,
                userRepository,
                organizationMemberRepository,
                ragRetrievalService,
                ragChatService,
                new RagPromptBuilder(),
                geminiChatService,
                new CitationService(),
                new RagProperties(5, 0.35d, 10),
                transactionTemplate
        );
        userId = UUID.randomUUID();
        currentUser = new User("alex@nexus.ai", "hash", "Alex", null);
        ReflectionTestUtils.setField(currentUser, "id", userId);

        NexusUserPrincipal principal = new NexusUserPrincipal(userId, "alex@nexus.ai", "hash", null, true);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())
        );
        when(userRepository.findById(userId)).thenReturn(Optional.of(currentUser));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        TenantContext.clear();
    }

    @Test
    void renameConversationUpdatesTitleForOwner() {
        UUID convId = UUID.randomUUID();
        Conversation conv = new Conversation(currentUser, null, "New Conversation");
        ReflectionTestUtils.setField(conv, "id", convId);

        when(conversationRepository.findById(convId)).thenReturn(Optional.of(conv));
        when(conversationRepository.save(any(Conversation.class))).thenAnswer(inv -> inv.getArgument(0));

        var renamed = chatService.renameConversation(
                convId, new com.nexus.chat.dto.ChatDto.RenameConversationRequest("Architecture Notes")
        );

        assertThat(renamed.title()).isEqualTo("Architecture Notes");
        verify(conversationRepository).save(conv);
    }

    @Test
    void deleteConversationCleansUpMessagesAndDeletesConversation() {
        UUID convId = UUID.randomUUID();
        Conversation conv = new Conversation(currentUser, null, "My Chat");
        ReflectionTestUtils.setField(conv, "id", convId);

        when(conversationRepository.findById(convId)).thenReturn(Optional.of(conv));

        chatService.deleteConversation(convId);

        verify(chatMessageRepository).deleteAllByConversationId(convId);
        verify(conversationRepository).delete(conv);
    }

    @Test
    void deleteConversationRejectsOtherUsersConversation() {
        User otherUser = new User("other@nexus.ai", "hash", "Other", null);
        ReflectionTestUtils.setField(otherUser, "id", UUID.randomUUID());
        UUID convId = UUID.randomUUID();
        Conversation otherConv = new Conversation(otherUser, null, "Private Chat");
        ReflectionTestUtils.setField(otherConv, "id", convId);

        when(conversationRepository.findById(convId)).thenReturn(Optional.of(otherConv));

        assertThatThrownBy(() -> chatService.deleteConversation(convId))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("Access denied");

        verify(chatMessageRepository, never()).deleteAllByConversationId(any());
        verify(conversationRepository, never()).delete(any());
    }

    @Test
    void deleteAllConversationsDeletesOnlyAuthorizedTenantConversations() {
        UUID tenantOrgId = UUID.randomUUID();
        TenantContext.setOrganizationId(tenantOrgId);
        when(organizationMemberRepository.existsByOrganizationIdAndUserIdAndStatus(
                tenantOrgId, userId, MembershipStatus.ACTIVE)).thenReturn(true);

        Organization foreignOrg = new Organization("Other", "other", currentUser);
        ReflectionTestUtils.setField(foreignOrg, "id", UUID.randomUUID());
        KnowledgeBase foreignKb = new KnowledgeBase(foreignOrg, null, "Foreign KB", null, currentUser);
        UUID foreignKbId = UUID.randomUUID();
        ReflectionTestUtils.setField(foreignKb, "id", foreignKbId);

        UUID ownedConvId = UUID.randomUUID();
        Conversation ownedConv = new Conversation(currentUser, null, "Owned");
        ReflectionTestUtils.setField(ownedConv, "id", ownedConvId);

        UUID foreignConvId = UUID.randomUUID();
        Conversation foreignConv = new Conversation(currentUser, foreignKb, "Foreign");
        ReflectionTestUtils.setField(foreignConv, "id", foreignConvId);

        when(conversationRepository.findAllByUserIdOrderByUpdatedAtDesc(userId))
                .thenReturn(List.of(ownedConv, foreignConv));
        when(ragRetrievalService.requireAuthorizedKnowledgeBase(foreignKbId, userId, tenantOrgId))
                .thenThrow(new ForbiddenException("Cross-tenant access denied"));

        int deleted = chatService.deleteAllConversations();

        assertThat(deleted).isEqualTo(1);
        verify(chatMessageRepository).deleteAllByConversationIdIn(List.of(ownedConvId));
        verify(conversationRepository).deleteAll(List.of(ownedConv));
    }
}

package com.nexus.integration;

import com.nexus.analytics.dto.AnalyticsDto;
import com.nexus.analytics.entity.AnalyticsEvent;
import com.nexus.analytics.entity.AnalyticsEventStatus;
import com.nexus.analytics.entity.AnalyticsEventType;
import com.nexus.analytics.repository.AnalyticsEventRepository;
import com.nexus.analytics.repository.AnalyticsRepository;
import com.nexus.chat.entity.ChatMessage;
import com.nexus.chat.entity.ChatMessageRole;
import com.nexus.chat.entity.Conversation;
import com.nexus.chat.repository.ChatMessageRepository;
import com.nexus.chat.repository.ConversationRepository;
import com.nexus.document.entity.Document;
import com.nexus.document.repository.DocumentRepository;
import com.nexus.knowledgebase.entity.KnowledgeBase;
import com.nexus.knowledgebase.repository.KnowledgeBaseRepository;
import com.nexus.organization.entity.MembershipStatus;
import com.nexus.organization.entity.Organization;
import com.nexus.organization.entity.OrganizationMember;
import com.nexus.organization.repository.OrganizationMemberRepository;
import com.nexus.organization.repository.OrganizationRepository;
import com.nexus.user.entity.Role;
import com.nexus.user.entity.RoleScope;
import com.nexus.user.entity.User;
import com.nexus.user.repository.RoleRepository;
import com.nexus.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class AnalyticsIntegrationTest {

    @Autowired
    private AnalyticsRepository analyticsRepository;

    @Autowired
    private AnalyticsEventRepository analyticsEventRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OrganizationRepository organizationRepository;

    @Autowired
    private OrganizationMemberRepository organizationMemberRepository;

    @Autowired
    private KnowledgeBaseRepository knowledgeBaseRepository;

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private ConversationRepository conversationRepository;

    @Autowired
    private ChatMessageRepository chatMessageRepository;

    @Test
    void shouldAggregateOverviewDocumentsConversationsAiUsageSearchAndDeduplicateEvents() {
        String s = UUID.randomUUID().toString().substring(0, 8);
        Role orgAdmin = roleRepository.saveAndFlush(new Role("ADMIN_" + s, RoleScope.ORGANIZATION, "Admin"));
        Role platUser = roleRepository.saveAndFlush(new Role("USER_" + s, RoleScope.PLATFORM, "User"));

        User userA = userRepository.saveAndFlush(new User("a+" + s + "@nexus.ai", "hash", "User A", platUser));
        User userB = userRepository.saveAndFlush(new User("b+" + s + "@nexus.ai", "hash", "User B", platUser));

        Organization orgA = organizationRepository.saveAndFlush(new Organization("Org A " + s, "org-a-" + s, userA));
        Organization orgB = organizationRepository.saveAndFlush(new Organization("Org B " + s, "org-b-" + s, userB));

        organizationMemberRepository.saveAndFlush(new OrganizationMember(orgA, userA, orgAdmin, MembershipStatus.ACTIVE));
        organizationMemberRepository.saveAndFlush(new OrganizationMember(orgB, userB, orgAdmin, MembershipStatus.ACTIVE));

        KnowledgeBase kbA = knowledgeBaseRepository.saveAndFlush(new KnowledgeBase(orgA, null, "KB A", null, userA));
        KnowledgeBase kbB = knowledgeBaseRepository.saveAndFlush(new KnowledgeBase(orgB, null, "KB B", null, userB));

        Document doc1 = new Document(kbA, userA, "indexed.pdf", "kba/1", "application/pdf", "pdf", 1024L, "c1-" + s);
        doc1.markProcessed(2, 1);
        doc1.markIndexed();
        documentRepository.saveAndFlush(doc1);

        Document doc2 = new Document(kbA, userA, "failed.txt", "kba/2", "text/plain", "txt", 512L, "c2-" + s);
        doc2.markFailed("Parse error");
        documentRepository.saveAndFlush(doc2);

        Document docB = new Document(kbB, userB, "other.pdf", "kbb/1", "application/pdf", "pdf", 2048L, "cb-" + s);
        docB.markProcessed(1, 1);
        docB.markIndexed();
        documentRepository.saveAndFlush(docB);

        Conversation activeConv = conversationRepository.saveAndFlush(new Conversation(userA, kbA, "Active Chat"));
        chatMessageRepository.saveAndFlush(new ChatMessage(activeConv, ChatMessageRole.USER, "Hello"));
        chatMessageRepository.saveAndFlush(new ChatMessage(activeConv, ChatMessageRole.ASSISTANT, "Hi"));

        Conversation deletedConv = conversationRepository.saveAndFlush(new Conversation(userA, kbA, "Deleted Chat"));
        chatMessageRepository.saveAndFlush(new ChatMessage(deletedConv, ChatMessageRole.USER, "Gone"));
        chatMessageRepository.deleteAllByConversationId(deletedConv.getId());
        conversationRepository.delete(deletedConv);
        conversationRepository.flush();

        // Persist analytics events
        String corr = "corr-" + s;
        analyticsEventRepository.saveAndFlush(new AnalyticsEvent(
                orgA.getId(), null, kbA.getId(), userA.getId(),
                AnalyticsEventType.SEARCH_EXECUTED, AnalyticsEventStatus.SUCCESS, 120L, 3, corr, null
        ));
        analyticsEventRepository.saveAndFlush(new AnalyticsEvent(
                orgA.getId(), null, kbA.getId(), userA.getId(),
                AnalyticsEventType.CHAT_QUOTA_EXCEEDED, AnalyticsEventStatus.QUOTA_EXCEEDED, 50L, null, "quota-" + s, null
        ));

        AnalyticsDto.OverviewResponse overviewA = analyticsRepository.fetchOverview(
                userA.getId(), orgA.getId(), null, null
        );
        assertThat(overviewA.totalDocuments()).isEqualTo(2);
        assertThat(overviewA.indexedDocuments()).isEqualTo(1);
        assertThat(overviewA.failedDocuments()).isEqualTo(1);
        assertThat(overviewA.totalStorageUsedBytes()).isEqualTo(1536L);
        assertThat(overviewA.totalConversations()).isEqualTo(1);
        assertThat(overviewA.totalChatMessages()).isEqualTo(2);
        assertThat(overviewA.totalSearches()).isEqualTo(1);
        assertThat(overviewA.activeMembers()).isEqualTo(1);

        AnalyticsDto.AiUsageAnalyticsResponse aiUsage = analyticsRepository.fetchAiUsageAnalytics(
                userA.getId(), orgA.getId(), null, null, null
        );
        assertThat(aiUsage.totalSearchRequests()).isEqualTo(1);
        assertThat(aiUsage.totalChatRequests()).isEqualTo(1);
        assertThat(aiUsage.quotaExceededRequests()).isEqualTo(1);

        AnalyticsDto.TeamAnalyticsResponse teamA = analyticsRepository.fetchTeamAnalytics(orgA.getId(), 0, 10);
        assertThat(teamA.totalMembers()).isEqualTo(1);
        assertThat(teamA.activeMembers()).isEqualTo(1);

        // Verify duplicate prevention via unique (event_type, correlation_id) at the end of the transaction
        assertThatThrownBy(() -> analyticsEventRepository.saveAndFlush(new AnalyticsEvent(
                orgA.getId(), null, kbA.getId(), userA.getId(),
                AnalyticsEventType.SEARCH_EXECUTED, AnalyticsEventStatus.SUCCESS, 120L, 3, corr, null
        ))).isInstanceOf(DataIntegrityViolationException.class);
    }
}

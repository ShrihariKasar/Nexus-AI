package com.nexus.integration;

import com.nexus.document.entity.Document;
import com.nexus.document.entity.DocumentChunk;
import com.nexus.document.repository.DocumentChunkRepository;
import com.nexus.document.repository.DocumentRepository;
import com.nexus.embedding.service.VectorStoreService;
import com.nexus.embedding.service.VectorStoreService.ChunkEmbeddingInput;
import com.nexus.embedding.service.VectorStoreService.SemanticSearchHit;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class VectorStoreIntegrationTest {

    @Autowired
    private VectorStoreService vectorStoreService;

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
    private DocumentChunkRepository chunkRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldPersistEmbeddingsRankByCosineDeduplicateDeleteAndEnforceTenantIsolation() {
        Role orgRole = roleRepository.saveAndFlush(
                new Role("ORG_TEST_" + shortId(), RoleScope.ORGANIZATION, "Org test role")
        );
        Role platformRole = roleRepository.saveAndFlush(
                new Role("USER_TEST_" + shortId(), RoleScope.PLATFORM, "Platform test role")
        );

        User tenantAUser = userRepository.saveAndFlush(
                new User("tenantA+" + shortId() + "@nexus.ai", "hash", "Tenant A User", platformRole)
        );
        User tenantBUser = userRepository.saveAndFlush(
                new User("tenantB+" + shortId() + "@nexus.ai", "hash", "Tenant B User", platformRole)
        );

        Organization orgA = organizationRepository.saveAndFlush(
                new Organization("Org A " + shortId(), "org-a-" + shortId(), tenantAUser)
        );
        Organization orgB = organizationRepository.saveAndFlush(
                new Organization("Org B " + shortId(), "org-b-" + shortId(), tenantBUser)
        );

        organizationMemberRepository.saveAndFlush(
                new OrganizationMember(orgA, tenantAUser, orgRole, MembershipStatus.ACTIVE)
        );
        organizationMemberRepository.saveAndFlush(
                new OrganizationMember(orgB, tenantBUser, orgRole, MembershipStatus.ACTIVE)
        );

        KnowledgeBase kbA = knowledgeBaseRepository.saveAndFlush(
                new KnowledgeBase(orgA, null, "KB A", "Tenant A KB", tenantAUser)
        );
        KnowledgeBase kbB = knowledgeBaseRepository.saveAndFlush(
                new KnowledgeBase(orgB, null, "KB B", "Tenant B KB", tenantBUser)
        );

        Document docA = new Document(kbA, tenantAUser, "a.txt", "a/" + UUID.randomUUID(), "text/plain", "txt", 100L, "sumA-" + shortId());
        docA.markProcessed(2, 1);
        docA.markIndexed();
        docA = documentRepository.saveAndFlush(docA);

        Document docB = new Document(kbB, tenantBUser, "b.txt", "b/" + UUID.randomUUID(), "text/plain", "txt", 100L, "sumB-" + shortId());
        docB.markProcessed(1, 1);
        docB.markIndexed();
        docB = documentRepository.saveAndFlush(docB);

        DocumentChunk chunkA1 = chunkRepository.saveAndFlush(
                new DocumentChunk(docA, 0, "Pgvector cosine similarity search", 5, 1, Map.of())
        );
        DocumentChunk chunkA2 = chunkRepository.saveAndFlush(
                new DocumentChunk(docA, 1, "Unrelated cooking recipe", 4, 2, Map.of())
        );
        DocumentChunk chunkB1 = chunkRepository.saveAndFlush(
                new DocumentChunk(docB, 0, "Tenant B confidential data", 4, 1, Map.of())
        );

        float[] vecMatch = unitVector(768, 0);
        float[] vecOrthogonal = unitVector(768, 1);

        vectorStoreService.upsertChunkEmbeddings(docA.getId(), kbA.getId(), "gemini-embedding-001", List.of(
                new ChunkEmbeddingInput(chunkA1.getId(), vecMatch),
                new ChunkEmbeddingInput(chunkA2.getId(), vecOrthogonal)
        ));
        // Duplicate upsert for same chunk_id should update instead of inserting duplicate row
        vectorStoreService.upsertChunkEmbeddings(docA.getId(), kbA.getId(), "gemini-embedding-001", List.of(
                new ChunkEmbeddingInput(chunkA1.getId(), vecMatch)
        ));
        vectorStoreService.upsertChunkEmbeddings(docB.getId(), kbB.getId(), "gemini-embedding-001", List.of(
                new ChunkEmbeddingInput(chunkB1.getId(), vecMatch)
        ));

        Integer countForDocA = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM document_chunk_embeddings WHERE document_id = ?",
                Integer.class,
                docA.getId()
        );
        assertThat(countForDocA).isEqualTo(2);

        // Tenant A search returns only Tenant A's matching chunk above threshold 0.5
        List<SemanticSearchHit> hitsA = vectorStoreService.searchSimilar(
                vecMatch, tenantAUser.getId(), orgA.getId(), null, 5, 0.5d
        );
        assertThat(hitsA).hasSize(1);
        assertThat(hitsA.get(0).chunkId()).isEqualTo(chunkA1.getId());
        assertThat(hitsA.get(0).similarityScore()).isGreaterThan(0.99d);

        // Tenant B cannot see Tenant A's KB even when passing kbA.getId()
        List<SemanticSearchHit> crossTenantHits = vectorStoreService.searchSimilar(
                vecMatch, tenantBUser.getId(), orgB.getId(), kbA.getId(), 5, 0.0d
        );
        assertThat(crossTenantHits).isEmpty();

        // Deleting docA embeddings removes all vector rows for docA
        int deleted = vectorStoreService.deleteByDocumentId(docA.getId());
        assertThat(deleted).isEqualTo(2);
    }

    private static float[] unitVector(int dim, int hotIndex) {
        float[] v = new float[dim];
        v[hotIndex] = 1.0f;
        return v;
    }

    private static String shortId() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}

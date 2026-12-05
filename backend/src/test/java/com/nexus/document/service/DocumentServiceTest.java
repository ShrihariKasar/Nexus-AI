package com.nexus.document.service;

import com.nexus.common.exception.BusinessException;
import com.nexus.common.exception.ConflictException;
import com.nexus.common.exception.ForbiddenException;
import com.nexus.document.config.DocumentProperties;
import com.nexus.document.dto.DocumentDto;
import com.nexus.document.entity.Document;
import com.nexus.document.entity.DocumentProcessingJob;
import com.nexus.document.entity.DocumentStatus;
import com.nexus.document.repository.DocumentChunkRepository;
import com.nexus.document.repository.DocumentProcessingJobRepository;
import com.nexus.document.repository.DocumentRepository;
import com.nexus.document.storage.DocumentStorageService;
import com.nexus.embedding.service.VectorStoreService;
import com.nexus.knowledgebase.entity.KnowledgeBase;
import com.nexus.knowledgebase.repository.KnowledgeBaseRepository;
import com.nexus.organization.entity.MembershipStatus;
import com.nexus.organization.entity.Organization;
import com.nexus.organization.repository.OrganizationMemberRepository;
import com.nexus.security.NexusUserPrincipal;
import com.nexus.security.TenantContext;
import com.nexus.user.entity.User;
import com.nexus.user.repository.UserRepository;
import com.nexus.workspace.repository.WorkspaceMemberRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DocumentServiceTest {

    @Mock
    private DocumentRepository documentRepository;
    @Mock
    private DocumentChunkRepository chunkRepository;
    @Mock
    private DocumentProcessingJobRepository jobRepository;
    @Mock
    private KnowledgeBaseRepository knowledgeBaseRepository;
    @Mock
    private OrganizationMemberRepository organizationMemberRepository;
    @Mock
    private WorkspaceMemberRepository workspaceMemberRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private DocumentStorageService storageService;
    @Mock
    private DocumentExtractionService extractionService;
    @Mock
    private DocumentProcessingJobService jobService;
    @Mock
    private TransactionTemplate transactionTemplate;
    @Mock
    private VectorStoreService vectorStoreService;

    private DocumentService documentService;
    private UUID userId;
    private UUID kbId;
    private User currentUser;
    private KnowledgeBase kb;

    @BeforeEach
    void setUp() {
        DocumentProperties props = new DocumentProperties(
                52_428_800L, List.of("pdf", "docx", "txt"), 5_000_000, 1000, 200, 5000, null
        );
        documentService = new DocumentService(
                documentRepository,
                chunkRepository,
                jobRepository,
                knowledgeBaseRepository,
                organizationMemberRepository,
                workspaceMemberRepository,
                userRepository,
                storageService,
                extractionService,
                jobService,
                props,
                transactionTemplate,
                vectorStoreService
        );

        userId = UUID.randomUUID();
        kbId = UUID.randomUUID();
        currentUser = new User("alex@nexus.ai", "hashed", "Alex Morgan", null);
        ReflectionTestUtils.setField(currentUser, "id", userId);

        kb = new KnowledgeBase(null, null, "Engineering KB", "Docs", currentUser);
        ReflectionTestUtils.setField(kb, "id", kbId);

        NexusUserPrincipal principal = new NexusUserPrincipal(userId, "alex@nexus.ai", "hashed", null, true);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        TenantContext.clear();
    }

    @Test
    void shouldUploadDocumentToStorageAndEnqueueProcessingJob() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "notes.txt", "text/plain", "Hello Nexus".getBytes(StandardCharsets.UTF_8)
        );
        when(userRepository.findById(userId)).thenReturn(Optional.of(currentUser));
        when(knowledgeBaseRepository.findById(kbId)).thenReturn(Optional.of(kb));
        when(extractionService.detectContentType(any(InputStream.class), eq("notes.txt"))).thenReturn("text/plain");
        when(documentRepository.existsByKnowledgeBaseIdAndChecksum(eq(kbId), any())).thenReturn(false);
        when(storageService.generateStorageKey(kbId, "txt")).thenReturn("kb/" + kbId + "/abc.txt");
        when(transactionTemplate.execute(any())).thenAnswer(inv -> {
            @SuppressWarnings("unchecked")
            TransactionCallback<Document> cb = inv.getArgument(0);
            return cb.doInTransaction((TransactionStatus) null);
        });
        when(documentRepository.save(any(Document.class))).thenAnswer(inv -> {
            Document d = inv.getArgument(0);
            ReflectionTestUtils.setField(d, "id", UUID.randomUUID());
            ReflectionTestUtils.setField(d, "createdAt", Instant.now());
            ReflectionTestUtils.setField(d, "updatedAt", Instant.now());
            return d;
        });

        DocumentDto.Response response = documentService.upload(file, kbId);

        assertThat(response.originalFilename()).isEqualTo("notes.txt");
        assertThat(response.status()).isEqualTo(DocumentStatus.UPLOADED);
        verify(storageService).upload(eq("kb/" + kbId + "/abc.txt"), any(), anyLong(), eq("text/plain"));
        verify(jobService).enqueueJob(any(Document.class));
    }

    @Test
    void shouldRejectEmptyAndUnsupportedFiles() {
        MockMultipartFile emptyFile = new MockMultipartFile("file", "empty.txt", "text/plain", new byte[0]);
        when(userRepository.findById(userId)).thenReturn(Optional.of(currentUser));
        when(knowledgeBaseRepository.findById(kbId)).thenReturn(Optional.of(kb));

        assertThatThrownBy(() -> documentService.upload(emptyFile, kbId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("empty");

        MockMultipartFile exeFile = new MockMultipartFile("file", "malware.exe", "application/octet-stream", "MZ".getBytes());
        assertThatThrownBy(() -> documentService.upload(exeFile, kbId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Unsupported file type");
    }

    @Test
    void shouldRejectDuplicateChecksumInSameKnowledgeBase() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "notes.txt", "text/plain", "Duplicate text".getBytes(StandardCharsets.UTF_8)
        );
        when(userRepository.findById(userId)).thenReturn(Optional.of(currentUser));
        when(knowledgeBaseRepository.findById(kbId)).thenReturn(Optional.of(kb));
        when(extractionService.detectContentType(any(), eq("notes.txt"))).thenReturn("text/plain");
        when(documentRepository.existsByKnowledgeBaseIdAndChecksum(eq(kbId), any())).thenReturn(true);

        assertThatThrownBy(() -> documentService.upload(file, kbId))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void shouldPreventCrossTenantAndUnauthorizedDocumentAccess() {
        UUID docId = UUID.randomUUID();
        UUID otherOrgId = UUID.randomUUID();
        Organization otherOrg = new Organization("Other Org", "other-org", currentUser);
        ReflectionTestUtils.setField(otherOrg, "id", otherOrgId);
        KnowledgeBase orgKb = new KnowledgeBase(otherOrg, null, "Org KB", null, currentUser);
        ReflectionTestUtils.setField(orgKb, "id", kbId);
        Document doc = new Document(orgKb, currentUser, "secret.txt", "kb/key.txt", "text/plain", "txt", 10L, "sum");
        ReflectionTestUtils.setField(doc, "id", docId);

        TenantContext.setOrganizationId(UUID.randomUUID());
        when(userRepository.findById(userId)).thenReturn(Optional.of(currentUser));
        when(documentRepository.findByIdWithKnowledgeBaseAndUser(docId)).thenReturn(Optional.of(doc));

        assertThatThrownBy(() -> documentService.getById(docId))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void shouldDeleteDocumentChunksMetadataAndStorageObject() {
        UUID docId = UUID.randomUUID();
        Document doc = new Document(kb, currentUser, "notes.txt", "kb/123/file.txt", "text/plain", "txt", 100L, "sum");
        ReflectionTestUtils.setField(doc, "id", docId);

        when(userRepository.findById(userId)).thenReturn(Optional.of(currentUser));
        when(documentRepository.findByIdWithKnowledgeBaseAndUser(docId)).thenReturn(Optional.of(doc));

        documentService.delete(docId);

        verify(jobRepository).deleteByDocumentId(docId);
        verify(chunkRepository).deleteAllByDocumentId(docId);
        verify(documentRepository).delete(doc);
        verify(storageService).delete("kb/123/file.txt");
    }
}

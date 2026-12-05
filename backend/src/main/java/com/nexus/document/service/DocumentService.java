package com.nexus.document.service;

import com.nexus.analytics.entity.AnalyticsEventStatus;
import com.nexus.analytics.entity.AnalyticsEventType;
import com.nexus.analytics.service.AnalyticsEventService;
import com.nexus.common.exception.BusinessException;
import com.nexus.common.exception.ConflictException;
import com.nexus.common.exception.ForbiddenException;
import com.nexus.common.exception.ResourceNotFoundException;
import com.nexus.common.exception.UnauthorizedException;
import com.nexus.common.response.PagedResponse;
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
import com.nexus.knowledgebase.entity.KnowledgeBaseStatus;
import com.nexus.knowledgebase.repository.KnowledgeBaseRepository;
import com.nexus.organization.entity.MembershipStatus;
import com.nexus.organization.repository.OrganizationMemberRepository;
import com.nexus.security.NexusUserPrincipal;
import com.nexus.security.TenantContext;
import com.nexus.user.entity.User;
import com.nexus.user.repository.UserRepository;
import com.nexus.workspace.repository.WorkspaceMemberRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class DocumentService {

    private static final Logger log = LoggerFactory.getLogger(DocumentService.class);

    private static final Map<String, Set<String>> ALLOWED_MIME_TYPES = Map.of(
            "pdf", Set.of("application/pdf"),
            "docx", Set.of(
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                    "application/x-tika-ooxml",
                    "application/zip"
            ),
            "txt", Set.of("text/plain")
    );

    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository chunkRepository;
    private final DocumentProcessingJobRepository jobRepository;
    private final KnowledgeBaseRepository knowledgeBaseRepository;
    private final OrganizationMemberRepository organizationMemberRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final UserRepository userRepository;
    private final DocumentStorageService storageService;
    private final DocumentExtractionService extractionService;
    private final DocumentProcessingJobService jobService;
    private final DocumentProperties properties;
    private final TransactionTemplate transactionTemplate;
    private final VectorStoreService vectorStoreService;
    private AnalyticsEventService analyticsEventService;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setAnalyticsEventService(AnalyticsEventService analyticsEventService) {
        this.analyticsEventService = analyticsEventService;
    }

    public DocumentService(
            DocumentRepository documentRepository,
            DocumentChunkRepository chunkRepository,
            DocumentProcessingJobRepository jobRepository,
            KnowledgeBaseRepository knowledgeBaseRepository,
            OrganizationMemberRepository organizationMemberRepository,
            WorkspaceMemberRepository workspaceMemberRepository,
            UserRepository userRepository,
            DocumentStorageService storageService,
            DocumentExtractionService extractionService,
            DocumentProcessingJobService jobService,
            DocumentProperties properties,
            TransactionTemplate transactionTemplate,
            VectorStoreService vectorStoreService
    ) {
        this.documentRepository = documentRepository;
        this.chunkRepository = chunkRepository;
        this.jobRepository = jobRepository;
        this.knowledgeBaseRepository = knowledgeBaseRepository;
        this.organizationMemberRepository = organizationMemberRepository;
        this.workspaceMemberRepository = workspaceMemberRepository;
        this.userRepository = userRepository;
        this.storageService = storageService;
        this.extractionService = extractionService;
        this.jobService = jobService;
        this.properties = properties;
        this.transactionTemplate = transactionTemplate;
        this.vectorStoreService = vectorStoreService;
    }

    @Transactional(readOnly = true)
    public PagedResponse<DocumentDto.Response> list(
            UUID knowledgeBaseId,
            String status,
            String search,
            Pageable pageable
    ) {
        User currentUser = requireAuthenticatedUser();
        if (knowledgeBaseId != null) {
            requireAuthorizedKnowledgeBase(knowledgeBaseId, currentUser.getId());
        }

        DocumentStatus parsedStatus = null;
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            try {
                parsedStatus = DocumentStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                throw new BusinessException("Unsupported document status filter: " + status);
            }
        }
        String normalizedSearch = (search != null && !search.isBlank()) ? search.trim().toLowerCase(Locale.ROOT) : null;
        final DocumentStatus statusFilter = parsedStatus;

        Specification<Document> spec = (root, query, cb) -> {
            var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
            predicates.add(cb.equal(root.get("uploadedBy").get("id"), currentUser.getId()));
            if (knowledgeBaseId != null) {
                predicates.add(cb.equal(root.get("knowledgeBase").get("id"), knowledgeBaseId));
            }
            if (statusFilter != null) {
                predicates.add(cb.equal(root.get("status"), statusFilter));
            }
            if (normalizedSearch != null) {
                predicates.add(cb.like(cb.lower(root.get("originalFilename")), "%" + normalizedSearch + "%"));
            }
            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };

        Page<Document> page = documentRepository.findAll(spec, pageable);
        return PagedResponse.from(page.map(DocumentService::toResponse));
    }

    public DocumentDto.Response upload(MultipartFile file, UUID knowledgeBaseId) {
        User currentUser = requireAuthenticatedUser();
        KnowledgeBase kb = requireAuthorizedKnowledgeBase(knowledgeBaseId, currentUser.getId());

        if (file == null || file.isEmpty()) {
            throw new BusinessException("Uploaded file must not be empty");
        }
        if (file.getSize() > properties.maxUploadSizeBytes()) {
            throw new BusinessException("File exceeds maximum allowed upload size of " + properties.maxUploadSizeBytes() + " bytes");
        }

        String safeFilename = sanitizeFilename(file.getOriginalFilename());
        String ext = extractExtension(safeFilename);
        if (!isAllowedExtension(ext)) {
            throw new BusinessException("Unsupported file type. Allowed extensions: " + properties.allowedExtensions());
        }

        byte[] fileBytes;
        try {
            fileBytes = file.getBytes();
        } catch (IOException ex) {
            throw new BusinessException("Failed to read uploaded file stream");
        }
        if (fileBytes.length == 0) {
            throw new BusinessException("Uploaded file must not be empty");
        }

        String detectedContentType = extractionService.detectContentType(
                new ByteArrayInputStream(fileBytes), safeFilename
        );
        validateMimeTypeMatchesExtension(ext, detectedContentType);

        String checksum = sha256Hex(fileBytes);
        if (documentRepository.existsByKnowledgeBaseIdAndChecksum(kb.getId(), checksum)) {
            throw new ConflictException("A document with identical content already exists in this knowledge base");
        }

        String storageKey = storageService.generateStorageKey(kb.getId(), ext);
        storageService.upload(storageKey, new ByteArrayInputStream(fileBytes), fileBytes.length, detectedContentType);

        try {
            Document savedDoc = transactionTemplate.execute(txStatus -> {
                KnowledgeBase managedKb = knowledgeBaseRepository.findById(kb.getId())
                        .orElseThrow(() -> new ResourceNotFoundException("KnowledgeBase", kb.getId()));

                Document doc = new Document(
                        managedKb,
                        currentUser,
                        safeFilename,
                        storageKey,
                        detectedContentType,
                        ext,
                        fileBytes.length,
                        checksum
                );
                doc = documentRepository.save(doc);
                jobService.enqueueJob(doc);
                managedKb.incrementDocumentCount();
                knowledgeBaseRepository.save(managedKb);
                return doc;
            });
            if (analyticsEventService != null) {
                analyticsEventService.record(
                        savedDoc.getKnowledgeBase().getOrganization() != null
                                ? savedDoc.getKnowledgeBase().getOrganization().getId()
                                : TenantContext.getOrganizationId().orElse(null),
                        savedDoc.getKnowledgeBase().getWorkspace() != null
                                ? savedDoc.getKnowledgeBase().getWorkspace().getId()
                                : null,
                        savedDoc.getKnowledgeBase().getId(),
                        currentUser.getId(),
                        AnalyticsEventType.DOCUMENT_UPLOADED,
                        AnalyticsEventStatus.SUCCESS,
                        null,
                        null,
                        "doc-upload-" + savedDoc.getId(),
                        Map.of("fileExtension", savedDoc.getFileExtension())
                );
            }
            return toResponse(savedDoc);
        } catch (RuntimeException ex) {
            cleanupStorageQuietly(storageKey);
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public DocumentDto.Response getById(UUID documentId) {
        User currentUser = requireAuthenticatedUser();
        Document document = requireAuthorizedDocument(documentId, currentUser.getId());
        return toResponse(document);
    }

    @Transactional(readOnly = true)
    public DocumentDto.StatusResponse getStatus(UUID documentId) {
        User currentUser = requireAuthenticatedUser();
        Document document = requireAuthorizedDocument(documentId, currentUser.getId());
        int retryCount = jobRepository.findByDocumentId(document.getId())
                .map(DocumentProcessingJob::getAttempts)
                .orElse(0);

        return new DocumentDto.StatusResponse(
                document.getId(),
                document.getStatus(),
                document.getTotalChunks(),
                retryCount,
                document.getErrorMessage(),
                document.getCreatedAt(),
                document.getUpdatedAt(),
                document.getProcessedAt()
        );
    }

    @Transactional
    public DocumentDto.Response retry(UUID documentId) {
        User currentUser = requireAuthenticatedUser();
        Document document = requireAuthorizedDocument(documentId, currentUser.getId());
        if (document.getStatus() != DocumentStatus.FAILED) {
            throw new BusinessException("Only FAILED documents can be retried");
        }
        jobService.resetForManualRetry(document);
        return toResponse(document);
    }

    @Transactional(readOnly = true)
    public DocumentDto.DownloadPayload download(UUID documentId) {
        User currentUser = requireAuthenticatedUser();
        Document document = requireAuthorizedDocument(documentId, currentUser.getId());
        InputStream stream = storageService.download(document.getStorageKey());
        String contentType = document.getContentType() != null
                ? document.getContentType()
                : "application/octet-stream";
        return new DocumentDto.DownloadPayload(
                document.getOriginalFilename(),
                contentType,
                document.getFileSize(),
                stream
        );
    }

    @Transactional(readOnly = true)
    public List<DocumentDto.ChunkResponse> getChunks(UUID documentId) {
        User currentUser = requireAuthenticatedUser();
        Document document = requireAuthorizedDocument(documentId, currentUser.getId());
        return chunkRepository.findAllByDocumentIdOrderByChunkIndexAsc(document.getId())
                .stream()
                .map(c -> new DocumentDto.ChunkResponse(
                        c.getId(),
                        c.getChunkIndex(),
                        c.getContent(),
                        c.getTokenCount(),
                        c.getPageNumber(),
                        c.getMetadata(),
                        c.getCreatedAt()
                ))
                .toList();
    }

    @Transactional
    public void delete(UUID documentId) {
        User currentUser = requireAuthenticatedUser();
        Document document = requireAuthorizedDocument(documentId, currentUser.getId());
        String storageKey = document.getStorageKey();
        KnowledgeBase kb = document.getKnowledgeBase();

        jobRepository.deleteByDocumentId(document.getId());
        vectorStoreService.deleteByDocumentId(document.getId());
        chunkRepository.deleteAllByDocumentId(document.getId());
        documentRepository.delete(document);
        kb.decrementDocumentCount();
        knowledgeBaseRepository.save(kb);

        cleanupStorageQuietly(storageKey);
    }

    private KnowledgeBase requireAuthorizedKnowledgeBase(UUID knowledgeBaseId, UUID userId) {
        KnowledgeBase kb = knowledgeBaseRepository.findById(knowledgeBaseId)
                .filter(k -> k.getStatus() == KnowledgeBaseStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("KnowledgeBase", knowledgeBaseId));

        enforceTenantAccess(kb, userId);

        if (!kb.getCreatedBy().getId().equals(userId)) {
            if (kb.getWorkspace() == null || !workspaceMemberRepository.existsByWorkspaceIdAndUserId(
                    kb.getWorkspace().getId(), userId)) {
                throw new ForbiddenException("Access denied to knowledge base");
            }
        }
        return kb;
    }

    private Document requireAuthorizedDocument(UUID documentId, UUID userId) {
        Document document = documentRepository.findByIdWithKnowledgeBaseAndUser(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document", documentId));

        KnowledgeBase kb = document.getKnowledgeBase();
        enforceTenantAccess(kb, userId);

        boolean isOwner = document.getUploadedBy().getId().equals(userId)
                || kb.getCreatedBy().getId().equals(userId);
        boolean isWorkspaceMember = kb.getWorkspace() != null
                && workspaceMemberRepository.existsByWorkspaceIdAndUserId(kb.getWorkspace().getId(), userId);

        if (!isOwner && !isWorkspaceMember) {
            throw new ForbiddenException("Access denied to document");
        }
        return document;
    }

    private void enforceTenantAccess(KnowledgeBase kb, UUID userId) {
        UUID tenantOrgId = TenantContext.getOrganizationId().orElse(null);
        if (kb.getOrganization() != null) {
            UUID kbOrgId = kb.getOrganization().getId();
            if (tenantOrgId != null && !kbOrgId.equals(tenantOrgId)) {
                throw new ForbiddenException("Resource does not belong to active tenant organization");
            }
            if (!organizationMemberRepository.existsByOrganizationIdAndUserIdAndStatus(
                    kbOrgId, userId, MembershipStatus.ACTIVE)) {
                throw new ForbiddenException("User is not an active member of resource organization");
            }
        } else if (tenantOrgId != null && !organizationMemberRepository.existsByOrganizationIdAndUserIdAndStatus(
                tenantOrgId, userId, MembershipStatus.ACTIVE)) {
            throw new ForbiddenException("User is not an active member of active tenant organization");
        }
    }

    private User requireAuthenticatedUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof NexusUserPrincipal principal)) {
            throw new UnauthorizedException("Authentication required");
        }
        User user = userRepository.findById(principal.getUserId())
                .orElseThrow(() -> new UnauthorizedException("Authenticated user not found"));
        if (!user.isActive()) {
            throw new UnauthorizedException("User account is not active");
        }
        return user;
    }

    private boolean isAllowedExtension(String ext) {
        return properties.allowedExtensions().stream()
                .map(e -> e.toLowerCase(Locale.ROOT))
                .anyMatch(e -> e.equals(ext));
    }

    private static void validateMimeTypeMatchesExtension(String ext, String detectedMime) {
        String normalizedMime = detectedMime != null ? detectedMime.toLowerCase(Locale.ROOT) : "";
        Set<String> allowed = ALLOWED_MIME_TYPES.getOrDefault(ext, Set.of());
        boolean matches = allowed.stream().anyMatch(normalizedMime::startsWith);
        if (!matches) {
            throw new BusinessException("File content type (" + detectedMime + ") does not match extension ." + ext);
        }
    }

    private static String sanitizeFilename(String rawFilename) {
        if (rawFilename == null || rawFilename.isBlank()) {
            throw new BusinessException("Filename is required");
        }
        String baseName = Paths.get(rawFilename).getFileName().toString().trim();
        if (baseName.contains("..") || baseName.contains("/") || baseName.contains("\\") || baseName.isBlank()) {
            throw new BusinessException("Invalid filename");
        }
        return baseName.length() > 500 ? baseName.substring(0, 500) : baseName;
    }

    private static String extractExtension(String filename) {
        int lastDot = filename.lastIndexOf('.');
        if (lastDot < 0 || lastDot == filename.length() - 1) {
            return "";
        }
        return filename.substring(lastDot + 1).toLowerCase(Locale.ROOT);
    }

    private static String sha256Hex(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(bytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    private void cleanupStorageQuietly(String storageKey) {
        try {
            if (storageKey != null && !storageKey.startsWith("legacy/")) {
                storageService.delete(storageKey);
            }
        } catch (Exception ex) {
            log.warn("Failed to cleanup storage object {}: {}", storageKey, ex.getMessage());
        }
    }

    private static DocumentDto.Response toResponse(Document d) {
        return new DocumentDto.Response(
                d.getId(),
                d.getFileName(),
                d.getOriginalFilename(),
                d.getFileType(),
                d.getFileExtension(),
                d.getContentType(),
                d.getFileSize(),
                d.getChecksum(),
                d.getStatus(),
                d.getChunkCount(),
                d.getTotalChunks(),
                d.getTotalPages(),
                d.getErrorMessage(),
                d.getKnowledgeBase().getId(),
                d.getCreatedAt(),
                d.getUpdatedAt(),
                d.getProcessedAt()
        );
    }
}

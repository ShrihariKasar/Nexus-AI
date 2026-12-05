package com.nexus.knowledgebase.service;

import com.nexus.common.exception.ResourceNotFoundException;
import com.nexus.common.exception.UnauthorizedException;
import com.nexus.knowledgebase.dto.KnowledgeBaseDto;
import com.nexus.knowledgebase.entity.KnowledgeBase;
import com.nexus.knowledgebase.entity.KnowledgeBaseStatus;
import com.nexus.knowledgebase.repository.KnowledgeBaseRepository;
import com.nexus.security.NexusUserPrincipal;
import com.nexus.user.entity.User;
import com.nexus.user.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class KnowledgeBaseService {

    private final KnowledgeBaseRepository knowledgeBaseRepository;
    private final UserRepository userRepository;

    public KnowledgeBaseService(
            KnowledgeBaseRepository knowledgeBaseRepository,
            UserRepository userRepository
    ) {
        this.knowledgeBaseRepository = knowledgeBaseRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<KnowledgeBaseDto.Response> list() {
        User currentUser = requireAuthenticatedUser();
        return knowledgeBaseRepository
                .findAllByCreatedByIdAndStatusOrderByCreatedAtDesc(currentUser.getId(), KnowledgeBaseStatus.ACTIVE)
                .stream()
                .map(KnowledgeBaseService::toResponse)
                .toList();
    }

    @Transactional
    public KnowledgeBaseDto.Response create(KnowledgeBaseDto.CreateRequest request) {
        User currentUser = requireAuthenticatedUser();
        KnowledgeBase kb = new KnowledgeBase(
                null,
                null,
                request.name().trim(),
                request.description() != null ? request.description().trim() : null,
                currentUser
        );
        kb = knowledgeBaseRepository.save(kb);
        return toResponse(kb);
    }

    @Transactional(readOnly = true)
    public KnowledgeBaseDto.Response getById(UUID id) {
        User currentUser = requireAuthenticatedUser();
        KnowledgeBase kb = findOwnedActiveKb(id, currentUser.getId());
        return toResponse(kb);
    }

    @Transactional
    public KnowledgeBaseDto.Response update(UUID id, KnowledgeBaseDto.UpdateRequest request) {
        User currentUser = requireAuthenticatedUser();
        KnowledgeBase kb = findOwnedActiveKb(id, currentUser.getId());
        kb.updateDetails(request.name(), request.description());
        kb = knowledgeBaseRepository.save(kb);
        return toResponse(kb);
    }

    @Transactional
    public void delete(UUID id) {
        User currentUser = requireAuthenticatedUser();
        KnowledgeBase kb = findOwnedActiveKb(id, currentUser.getId());
        kb.archive();
        knowledgeBaseRepository.save(kb);
    }

    private KnowledgeBase findOwnedActiveKb(UUID id, UUID userId) {
        return knowledgeBaseRepository.findByIdAndCreatedByIdAndStatus(id, userId, KnowledgeBaseStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("KnowledgeBase", id));
    }

    private User requireAuthenticatedUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof NexusUserPrincipal principal)) {
            throw new UnauthorizedException("Authentication required");
        }
        return userRepository.findById(principal.getUserId())
                .orElseThrow(() -> new UnauthorizedException("Authenticated user not found"));
    }

    private static KnowledgeBaseDto.Response toResponse(KnowledgeBase kb) {
        return new KnowledgeBaseDto.Response(
                kb.getId(),
                kb.getName(),
                kb.getDescription(),
                kb.getDocumentCount(),
                kb.getCreatedAt(),
                kb.getUpdatedAt()
        );
    }
}

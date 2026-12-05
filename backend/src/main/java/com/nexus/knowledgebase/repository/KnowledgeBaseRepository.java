package com.nexus.knowledgebase.repository;

import com.nexus.knowledgebase.entity.KnowledgeBase;
import com.nexus.knowledgebase.entity.KnowledgeBaseStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface KnowledgeBaseRepository extends JpaRepository<KnowledgeBase, UUID> {

    List<KnowledgeBase> findAllByCreatedByIdAndStatusOrderByCreatedAtDesc(UUID createdById, KnowledgeBaseStatus status);

    Optional<KnowledgeBase> findByIdAndCreatedByIdAndStatus(UUID id, UUID createdById, KnowledgeBaseStatus status);

    long countByCreatedByIdAndStatus(UUID createdById, KnowledgeBaseStatus status);
}

package com.nexus.document.repository;

import com.nexus.document.entity.DocumentProcessingJob;
import com.nexus.document.entity.JobStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DocumentProcessingJobRepository extends JpaRepository<DocumentProcessingJob, UUID> {

    Optional<DocumentProcessingJob> findByDocumentId(UUID documentId);

    boolean existsByDocumentIdAndStatusIn(UUID documentId, List<JobStatus> statuses);

    @Query("""
            SELECT j.id FROM DocumentProcessingJob j
            WHERE j.status = :status
              AND j.nextRunAt <= :now
            ORDER BY j.nextRunAt ASC
            """)
    List<UUID> findReadyJobIds(
            @Param("status") JobStatus status,
            @Param("now") Instant now,
            Pageable pageable
    );

    @Modifying
    @Query("""
            UPDATE DocumentProcessingJob j
            SET j.status = :pendingStatus,
                j.lockedAt = NULL,
                j.updatedAt = :now
            WHERE j.status = :processingStatus
              AND j.lockedAt < :staleBefore
            """)
    int recoverStaleProcessingJobs(
            @Param("processingStatus") JobStatus processingStatus,
            @Param("pendingStatus") JobStatus pendingStatus,
            @Param("staleBefore") Instant staleBefore,
            @Param("now") Instant now
    );

    void deleteByDocumentId(UUID documentId);
}

package com.nexus.workspace.repository;

import com.nexus.workspace.entity.Workspace;
import com.nexus.workspace.entity.WorkspaceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WorkspaceRepository extends JpaRepository<Workspace, UUID> {

    Optional<Workspace> findByIdAndOrganizationId(UUID id, UUID organizationId);

    List<Workspace> findAllByOrganizationIdAndStatusOrderByCreatedAtDesc(UUID organizationId, WorkspaceStatus status);

    boolean existsByOrganizationIdAndSlug(UUID organizationId, String slug);

    @Query("""
            SELECT w FROM Workspace w
            JOIN FETCH w.organization o
            LEFT JOIN FETCH w.createdBy cb
            WHERE w.id = :workspaceId
            """)
    Optional<Workspace> findByIdWithOrganization(@Param("workspaceId") UUID workspaceId);
}

package com.nexus.workspace.repository;

import com.nexus.workspace.entity.WorkspaceMember;
import com.nexus.workspace.entity.WorkspaceRole;
import com.nexus.workspace.entity.WorkspaceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WorkspaceMemberRepository extends JpaRepository<WorkspaceMember, UUID> {

    @Query("""
            SELECT wm FROM WorkspaceMember wm
            JOIN FETCH wm.user u
            WHERE wm.workspace.id = :workspaceId
            ORDER BY wm.joinedAt ASC
            """)
    List<WorkspaceMember> findAllByWorkspaceIdWithUser(@Param("workspaceId") UUID workspaceId);

    Optional<WorkspaceMember> findByWorkspaceIdAndUserId(UUID workspaceId, UUID userId);

    boolean existsByWorkspaceIdAndUserId(UUID workspaceId, UUID userId);

    long countByWorkspaceIdAndRole(UUID workspaceId, WorkspaceRole role);

    @Query("""
            SELECT wm FROM WorkspaceMember wm
            JOIN FETCH wm.workspace w
            JOIN FETCH w.organization o
            LEFT JOIN FETCH w.createdBy cb
            WHERE wm.user.id = :userId
              AND w.status = :status
              AND o.active = true
            ORDER BY w.createdAt DESC
            """)
    List<WorkspaceMember> findAccessibleMemberships(
            @Param("userId") UUID userId,
            @Param("status") WorkspaceStatus status
    );

    @Query("""
            SELECT wm FROM WorkspaceMember wm
            JOIN FETCH wm.workspace w
            JOIN FETCH w.organization o
            LEFT JOIN FETCH w.createdBy cb
            WHERE wm.user.id = :userId
              AND o.id = :organizationId
              AND w.status = :status
              AND o.active = true
            ORDER BY w.createdAt DESC
            """)
    List<WorkspaceMember> findAccessibleMembershipsByOrganization(
            @Param("userId") UUID userId,
            @Param("organizationId") UUID organizationId,
            @Param("status") WorkspaceStatus status
    );

    void deleteByWorkspaceIdAndUserId(UUID workspaceId, UUID userId);
}

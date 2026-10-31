package com.nexus.repository;

import com.nexus.entity.Workspace;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface WorkspaceRepository extends JpaRepository<Workspace, UUID> {
    List<Workspace> findByOwnerId(UUID ownerId);
    List<Workspace> findByOrganizationId(UUID organizationId);
    Optional<Workspace> findByIdAndOwnerId(UUID id, UUID ownerId);

    @Query("SELECT w FROM Workspace w WHERE w.owner.id = :userId OR w.id IN " +
           "(SELECT wm.workspace.id FROM WorkspaceMember wm WHERE wm.user.id = :userId)")
    List<Workspace> findAllWorkspacesForUser(@Param("userId") UUID userId);
}

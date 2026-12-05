package com.nexus.team.controller;

import com.nexus.common.response.ApiResponse;
import com.nexus.team.dto.TeamDto;
import com.nexus.team.service.TeamService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/team")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Team", description = "Workspace team members and role management")
public class TeamController {

    private final TeamService teamService;

    public TeamController(TeamService teamService) {
        this.teamService = teamService;
    }

    @GetMapping("/members")
    @Operation(summary = "List team members in active workspace")
    public ResponseEntity<ApiResponse<List<TeamDto.TeamMemberResponse>>> getMembers(
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(teamService.getMembers(workspaceId)));
    }

    @PostMapping("/invite")
    @Operation(summary = "Invite a registered user into the active workspace")
    public ResponseEntity<ApiResponse<TeamDto.TeamMemberResponse>> inviteMember(
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            @Valid @RequestBody TeamDto.InviteMemberRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(teamService.inviteMember(workspaceId, request)));
    }

    @PutMapping("/members/{memberId}/role")
    @Operation(summary = "Update a workspace member's role")
    public ResponseEntity<ApiResponse<TeamDto.TeamMemberResponse>> updateRole(
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            @PathVariable UUID memberId,
            @Valid @RequestBody TeamDto.UpdateRoleRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(teamService.updateMemberRole(workspaceId, memberId, request)));
    }

    @DeleteMapping("/members/{memberId}")
    @Operation(summary = "Remove a member from the workspace")
    public ResponseEntity<Void> removeMember(
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            @PathVariable UUID memberId
    ) {
        teamService.removeMember(workspaceId, memberId);
        return ResponseEntity.noContent().build();
    }
}

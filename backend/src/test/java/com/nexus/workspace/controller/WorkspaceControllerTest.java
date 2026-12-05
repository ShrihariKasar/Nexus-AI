package com.nexus.workspace.controller;

import com.nexus.common.exception.GlobalExceptionHandler;
import com.nexus.security.CorsProperties;
import com.nexus.security.JwtAuthenticationFilter;
import com.nexus.security.JwtProperties;
import com.nexus.security.JwtService;
import com.nexus.security.NexusUserPrincipal;
import com.nexus.security.RestAccessDeniedHandler;
import com.nexus.security.RestAuthenticationEntryPoint;
import com.nexus.security.SecurityConfig;
import com.nexus.workspace.dto.WorkspaceMemberResponse;
import com.nexus.workspace.dto.WorkspaceResponse;
import com.nexus.workspace.entity.WorkspaceRole;
import com.nexus.workspace.entity.WorkspaceStatus;
import com.nexus.workspace.service.WorkspaceService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = WorkspaceController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtService.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        GlobalExceptionHandler.class,
        WorkspaceControllerTest.TestPropsConfig.class
})
@ImportAutoConfiguration(SecurityAutoConfiguration.class)
@TestPropertySource(properties = {
        "nexus.security.jwt.secret=nexus-test-secret-key-at-least-32-bytes-long-12345",
        "nexus.security.jwt.issuer=nexus-api",
        "nexus.security.jwt.access-token-expiration=PT15M",
        "nexus.security.jwt.refresh-token-expiration=P7D",
        "nexus.security.cors.allowed-origins=http://localhost:5173",
        "nexus.security.cors.allowed-methods=GET,POST,PUT,DELETE",
        "nexus.security.cors.allowed-headers=Authorization,Content-Type",
        "nexus.security.cors.exposed-headers=X-Correlation-ID",
        "nexus.security.cors.allow-credentials=true",
        "nexus.security.cors.max-age=3600",
        "springdoc.api-docs.enabled=false"
})
class WorkspaceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private WorkspaceService workspaceService;

    private String generateToken(UUID userId) {
        return jwtService.generateAccessToken(
                new NexusUserPrincipal(userId, "alex@nexus.ai", "", null, true)
        );
    }

    @Test
    void shouldRejectUnauthenticatedAccessWith401() throws Exception {
        mockMvc.perform(get("/api/v1/workspaces"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("NX-4010"));
    }

    @Test
    void shouldCreateWorkspaceAndReturn201() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();
        WorkspaceResponse response = new WorkspaceResponse(
                workspaceId, orgId, "Engineering KB", "engineering-kb", "Engineering docs",
                WorkspaceStatus.ACTIVE, true, WorkspaceRole.OWNER, userId, Instant.now(), Instant.now()
        );
        when(workspaceService.createWorkspace(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/workspaces")
                        .header("Authorization", "Bearer " + generateToken(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Engineering KB",
                                  "description": "Engineering docs"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(workspaceId.toString()))
                .andExpect(jsonPath("$.data.name").value("Engineering KB"))
                .andExpect(jsonPath("$.data.currentUserRole").value("OWNER"));
    }

    @Test
    void shouldRejectInvalidWorkspacePayloadWith400() throws Exception {
        UUID userId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/workspaces")
                        .header("Authorization", "Bearer " + generateToken(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "",
                                  "slug": "INVALID SLUG!"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("NX-4001"));
    }

    @Test
    void shouldListAccessibleWorkspaces() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();
        when(workspaceService.getAccessibleWorkspaces()).thenReturn(List.of(
                new WorkspaceResponse(
                        workspaceId, orgId, "Product KB", "product-kb", null,
                        WorkspaceStatus.ACTIVE, true, WorkspaceRole.OWNER, userId, Instant.now(), Instant.now()
                )
        ));

        mockMvc.perform(get("/api/v1/workspaces")
                        .header("Authorization", "Bearer " + generateToken(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value(workspaceId.toString()))
                .andExpect(jsonPath("$.data[0].slug").value("product-kb"));
    }

    @Test
    void shouldGetWorkspaceById() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();
        when(workspaceService.getWorkspaceById(workspaceId)).thenReturn(
                new WorkspaceResponse(
                        workspaceId, orgId, "Product KB", "product-kb", "Specs",
                        WorkspaceStatus.ACTIVE, true, WorkspaceRole.ADMIN, userId, Instant.now(), Instant.now()
                )
        );

        mockMvc.perform(get("/api/v1/workspaces/" + workspaceId)
                        .header("Authorization", "Bearer " + generateToken(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(workspaceId.toString()))
                .andExpect(jsonPath("$.data.name").value("Product KB"));
    }

    @Test
    void shouldUpdateWorkspaceAndReturn200() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();
        when(workspaceService.updateWorkspace(eq(workspaceId), any())).thenReturn(
                new WorkspaceResponse(
                        workspaceId, orgId, "Updated KB", "product-kb", "Updated",
                        WorkspaceStatus.ACTIVE, true, WorkspaceRole.OWNER, userId, Instant.now(), Instant.now()
                )
        );

        mockMvc.perform(put("/api/v1/workspaces/" + workspaceId)
                        .header("Authorization", "Bearer " + generateToken(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Updated KB",
                                  "description": "Updated"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.name").value("Updated KB"));
    }

    @Test
    void shouldArchiveWorkspaceAndReturn204() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/workspaces/" + workspaceId)
                        .header("Authorization", "Bearer " + generateToken(userId)))
                .andExpect(status().isNoContent());

        verify(workspaceService).archiveWorkspace(workspaceId);
    }

    @Test
    void shouldAddWorkspaceMemberAndReturn201() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        WorkspaceMemberResponse memberResponse = new WorkspaceMemberResponse(
                UUID.randomUUID(),
                workspaceId,
                targetUserId,
                WorkspaceRole.MEMBER,
                "MEMBER",
                new WorkspaceMemberResponse.MemberUserSummary(targetUserId, "bob@nexus.ai", "Bob Lee"),
                Instant.now(),
                Instant.now()
        );
        when(workspaceService.addMember(eq(workspaceId), any())).thenReturn(memberResponse);

        mockMvc.perform(post("/api/v1/workspaces/" + workspaceId + "/members")
                        .header("Authorization", "Bearer " + generateToken(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": "%s",
                                  "role": "MEMBER"
                                }
                                """.formatted(targetUserId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.userId").value(targetUserId.toString()))
                .andExpect(jsonPath("$.data.role").value("MEMBER"));
    }

    @Test
    void shouldUpdateMemberRoleAndReturn200() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        WorkspaceMemberResponse memberResponse = new WorkspaceMemberResponse(
                UUID.randomUUID(),
                workspaceId,
                targetUserId,
                WorkspaceRole.ADMIN,
                "ADMIN",
                new WorkspaceMemberResponse.MemberUserSummary(targetUserId, "bob@nexus.ai", "Bob Lee"),
                Instant.now(),
                Instant.now()
        );
        when(workspaceService.updateMemberRole(eq(workspaceId), eq(targetUserId), any())).thenReturn(memberResponse);

        mockMvc.perform(put("/api/v1/workspaces/" + workspaceId + "/members/" + targetUserId + "/role")
                        .header("Authorization", "Bearer " + generateToken(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "role": "ADMIN"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.role").value("ADMIN"));
    }

    @Test
    void shouldRemoveMemberAndReturn204() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/workspaces/" + workspaceId + "/members/" + targetUserId)
                        .header("Authorization", "Bearer " + generateToken(userId)))
                .andExpect(status().isNoContent());

        verify(workspaceService).removeMember(workspaceId, targetUserId);
    }

    @TestConfiguration
    @EnableConfigurationProperties({JwtProperties.class, CorsProperties.class})
    static class TestPropsConfig {
    }
}

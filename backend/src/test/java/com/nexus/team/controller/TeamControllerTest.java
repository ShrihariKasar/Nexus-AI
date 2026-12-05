package com.nexus.team.controller;

import com.nexus.common.exception.GlobalExceptionHandler;
import com.nexus.security.CorsProperties;
import com.nexus.security.JwtAuthenticationFilter;
import com.nexus.security.JwtProperties;
import com.nexus.security.JwtService;
import com.nexus.security.NexusUserPrincipal;
import com.nexus.security.RestAccessDeniedHandler;
import com.nexus.security.RestAuthenticationEntryPoint;
import com.nexus.security.SecurityConfig;
import com.nexus.team.dto.TeamDto;
import com.nexus.team.service.TeamService;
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

@WebMvcTest(controllers = TeamController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtService.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        GlobalExceptionHandler.class,
        TeamControllerTest.TestPropsConfig.class
})
@ImportAutoConfiguration(SecurityAutoConfiguration.class)
@TestPropertySource(properties = {
        "nexus.security.jwt.secret=nexus-test-secret-key-at-least-32-bytes-long-12345",
        "nexus.security.jwt.issuer=nexus-api",
        "nexus.security.jwt.access-token-expiration=PT15M",
        "nexus.security.jwt.refresh-token-expiration=P7D",
        "nexus.security.cors.allowed-origins=http://localhost:5173",
        "nexus.security.cors.allowed-methods=GET,POST,PUT,DELETE",
        "nexus.security.cors.allowed-headers=Authorization,Content-Type,X-Workspace-Id",
        "nexus.security.cors.exposed-headers=X-Correlation-ID",
        "nexus.security.cors.allow-credentials=true",
        "nexus.security.cors.max-age=3600",
        "springdoc.api-docs.enabled=false"
})
class TeamControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private TeamService teamService;

    private String token() {
        return jwtService.generateAccessToken(
                new NexusUserPrincipal(UUID.randomUUID(), "alex@nexus.ai", "", null, true)
        );
    }

    @Test
    void shouldListInviteUpdateAndRemoveMembers() throws Exception {
        UUID memberId = UUID.randomUUID();
        when(teamService.getMembers(null)).thenReturn(List.of(
                new TeamDto.TeamMemberResponse(memberId, "Alex", "alex@nexus.ai", "OWNER", Instant.now(), null)
        ));
        when(teamService.inviteMember(eq(null), any())).thenReturn(
                new TeamDto.TeamMemberResponse(memberId, "Sam", "sam@nexus.ai", "MEMBER", Instant.now(), null)
        );
        when(teamService.updateMemberRole(eq(null), eq(memberId), any())).thenReturn(
                new TeamDto.TeamMemberResponse(memberId, "Sam", "sam@nexus.ai", "ADMIN", Instant.now(), null)
        );

        mockMvc.perform(get("/api/v1/team/members")
                        .header("Authorization", "Bearer " + token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].role").value("OWNER"));

        mockMvc.perform(post("/api/v1/team/invite")
                        .header("Authorization", "Bearer " + token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"sam@nexus.ai\",\"role\":\"MEMBER\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.email").value("sam@nexus.ai"));

        mockMvc.perform(put("/api/v1/team/members/" + memberId + "/role")
                        .header("Authorization", "Bearer " + token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"ADMIN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("ADMIN"));

        mockMvc.perform(delete("/api/v1/team/members/" + memberId)
                        .header("Authorization", "Bearer " + token()))
                .andExpect(status().isNoContent());

        verify(teamService).removeMember(null, memberId);
    }

    @TestConfiguration
    @EnableConfigurationProperties({JwtProperties.class, CorsProperties.class})
    static class TestPropsConfig {
    }
}

package com.nexus.analytics.controller;

import com.nexus.analytics.dto.AnalyticsDto;
import com.nexus.analytics.service.AnalyticsService;
import com.nexus.common.exception.ForbiddenException;
import com.nexus.common.exception.GlobalExceptionHandler;
import com.nexus.common.response.PagedResponse;
import com.nexus.security.CorsProperties;
import com.nexus.security.JwtAuthenticationFilter;
import com.nexus.security.JwtProperties;
import com.nexus.security.JwtService;
import com.nexus.security.NexusUserPrincipal;
import com.nexus.security.RestAccessDeniedHandler;
import com.nexus.security.RestAuthenticationEntryPoint;
import com.nexus.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AnalyticsController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtService.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        GlobalExceptionHandler.class,
        AnalyticsControllerTest.TestPropsConfig.class
})
@ImportAutoConfiguration(SecurityAutoConfiguration.class)
@TestPropertySource(properties = {
        "nexus.security.jwt.secret=nexus-test-secret-key-at-least-32-bytes-long-12345",
        "nexus.security.jwt.issuer=nexus-api",
        "nexus.security.jwt.access-token-expiration=PT15M",
        "nexus.security.jwt.refresh-token-expiration=P7D",
        "nexus.security.cors.allowed-origins=http://localhost:5173",
        "nexus.security.cors.allowed-methods=GET,POST",
        "nexus.security.cors.allowed-headers=Authorization,Content-Type",
        "nexus.security.cors.exposed-headers=X-Correlation-ID",
        "nexus.security.cors.allow-credentials=true",
        "nexus.security.cors.max-age=3600",
        "springdoc.api-docs.enabled=false"
})
class AnalyticsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private AnalyticsService analyticsService;

    @Test
    void shouldReturnDashboardStatsWhenAuthenticated() throws Exception {
        String token = jwtService.generateAccessToken(
                new NexusUserPrincipal(UUID.randomUUID(), "alex@nexus.ai", "", null, true)
        );
        when(analyticsService.getDashboardStats()).thenReturn(
                new AnalyticsDto.DashboardStats(0L, 2L, 5L, 0L, List.of(), List.of())
        );

        mockMvc.perform(get("/api/v1/analytics/dashboard")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalKnowledgeBases").value(2))
                .andExpect(jsonPath("$.data.totalQueries").value(5));
    }

    @Test
    void shouldReturnOverviewAndSubAnalyticsEndpoints() throws Exception {
        String token = jwtService.generateAccessToken(
                new NexusUserPrincipal(UUID.randomUUID(), "alex@nexus.ai", "", null, true)
        );
        when(analyticsService.getOverview(null, null)).thenReturn(
                new AnalyticsDto.OverviewResponse(10, 8, 1, 1, 2, 4, 12, 7, 2048, 3, List.of(), List.of())
        );
        when(analyticsService.getDocumentAnalytics("30d", null, null, 0, 10)).thenReturn(
                new AnalyticsDto.DocumentAnalyticsResponse(10, 1, List.of(), List.of(), List.of(), List.of(),
                        new PagedResponse<>(List.of(), 0, 10, 0, 0, false, false))
        );
        when(analyticsService.getTeamAnalytics(0, 10)).thenThrow(new ForbiddenException("Admin required"));

        mockMvc.perform(get("/api/v1/analytics/overview")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.indexedDocuments").value(8))
                .andExpect(jsonPath("$.data.activeMembers").value(3));

        mockMvc.perform(get("/api/v1/analytics/documents?period=30d")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalUploaded").value(10));

        mockMvc.perform(get("/api/v1/analytics/team")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @TestConfiguration
    @EnableConfigurationProperties({JwtProperties.class, CorsProperties.class})
    static class TestPropsConfig {
    }
}

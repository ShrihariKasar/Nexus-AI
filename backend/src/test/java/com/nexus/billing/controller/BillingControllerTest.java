package com.nexus.billing.controller;

import com.nexus.billing.dto.BillingDto;
import com.nexus.billing.service.BillingService;
import com.nexus.common.exception.GlobalExceptionHandler;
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

@WebMvcTest(controllers = BillingController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtService.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        GlobalExceptionHandler.class,
        BillingControllerTest.TestPropsConfig.class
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
class BillingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private BillingService billingService;

    @Test
    void shouldReturnActivePlanAndHistory() throws Exception {
        String token = jwtService.generateAccessToken(
                new NexusUserPrincipal(UUID.randomUUID(), "alex@nexus.ai", "", null, true)
        );
        when(billingService.getActivePlan()).thenReturn(
                new BillingDto.BillingPlanResponse("FREE", 3, 10, 1024, 52_428_800L, 12, 100)
        );
        when(billingService.getBillingHistory()).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/billing/plan")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.planName").value("FREE"))
                .andExpect(jsonPath("$.data.documentsUsed").value(3))
                .andExpect(jsonPath("$.data.queriesUsed").value(12));

        mockMvc.perform(get("/api/v1/billing/history")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray());
    }

    @TestConfiguration
    @EnableConfigurationProperties({JwtProperties.class, CorsProperties.class})
    static class TestPropsConfig {
    }
}

package com.nexus.knowledgebase.controller;

import com.nexus.common.exception.GlobalExceptionHandler;
import com.nexus.knowledgebase.dto.KnowledgeBaseDto;
import com.nexus.knowledgebase.service.KnowledgeBaseService;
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
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = KnowledgeBaseController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtService.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        GlobalExceptionHandler.class,
        KnowledgeBaseControllerTest.TestPropsConfig.class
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
class KnowledgeBaseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private KnowledgeBaseService knowledgeBaseService;

    private String token() {
        return jwtService.generateAccessToken(
                new NexusUserPrincipal(UUID.randomUUID(), "alex@nexus.ai", "", null, true)
        );
    }

    @Test
    void shouldListKnowledgeBasesWhenAuthenticated() throws Exception {
        UUID kbId = UUID.randomUUID();
        when(knowledgeBaseService.list()).thenReturn(List.of(
                new KnowledgeBaseDto.Response(kbId, "Engineering KB", "Specs", 0, Instant.now(), Instant.now())
        ));

        mockMvc.perform(get("/api/v1/knowledge-bases")
                        .header("Authorization", "Bearer " + token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value(kbId.toString()))
                .andExpect(jsonPath("$.data[0].name").value("Engineering KB"));
    }

    @Test
    void shouldCreateKnowledgeBaseAndReturn201() throws Exception {
        UUID kbId = UUID.randomUUID();
        when(knowledgeBaseService.create(any())).thenReturn(
                new KnowledgeBaseDto.Response(kbId, "HR Policies", "Handbook", 0, Instant.now(), Instant.now())
        );

        mockMvc.perform(post("/api/v1/knowledge-bases")
                        .header("Authorization", "Bearer " + token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"HR Policies\",\"description\":\"Handbook\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.name").value("HR Policies"));
    }

    @Test
    void shouldDeleteKnowledgeBaseAndReturn204() throws Exception {
        UUID kbId = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/knowledge-bases/" + kbId)
                        .header("Authorization", "Bearer " + token()))
                .andExpect(status().isNoContent());

        verify(knowledgeBaseService).delete(kbId);
    }

    @TestConfiguration
    @EnableConfigurationProperties({JwtProperties.class, CorsProperties.class})
    static class TestPropsConfig {
    }
}

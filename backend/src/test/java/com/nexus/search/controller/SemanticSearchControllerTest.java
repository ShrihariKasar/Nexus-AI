package com.nexus.search.controller;

import com.nexus.common.exception.GlobalExceptionHandler;
import com.nexus.embedding.exception.QuotaExceededException;
import com.nexus.search.dto.SemanticSearchDto;
import com.nexus.search.service.SemanticSearchService;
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
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = SemanticSearchController.class)
@ImportAutoConfiguration(SecurityAutoConfiguration.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtService.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        GlobalExceptionHandler.class,
        SemanticSearchControllerTest.Config.class
})
@TestPropertySource(properties = {
        "nexus.security.jwt.secret=test-jwt-secret-key-at-least-32-bytes-long-for-hmac",
        "nexus.security.jwt.issuer=nexus-test",
        "nexus.security.jwt.access-token-expiration=PT15M",
        "nexus.security.jwt.refresh-token-expiration=P7D",
        "nexus.security.cors.allowed-origins=http://localhost:5173",
        "nexus.security.cors.allowed-methods=GET,POST,DELETE",
        "nexus.security.cors.allowed-headers=Authorization,Content-Type",
        "nexus.security.cors.exposed-headers=X-Correlation-ID",
        "nexus.security.cors.allow-credentials=true",
        "nexus.security.cors.max-age=3600"
})
class SemanticSearchControllerTest {

    @TestConfiguration
    @EnableConfigurationProperties({JwtProperties.class, CorsProperties.class})
    static class Config {
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private SemanticSearchService semanticSearchService;

    @Test
    void semanticSearchRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/v1/search/semantic")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"test\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void semanticSearchValidatesBlankQuery() throws Exception {
        mockMvc.perform(post("/api/v1/search/semantic")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("NX-4001"));
    }

    @Test
    void semanticSearchReturnsResults() throws Exception {
        UUID docId = UUID.randomUUID();
        UUID chunkId = UUID.randomUUID();
        UUID kbId = UUID.randomUUID();
        when(semanticSearchService.search(any())).thenReturn(List.of(
                new SemanticSearchDto.ResultItem(docId, "manual.pdf", chunkId, "Relevant excerpt", 3, 0.89d, kbId)
        ));

        mockMvc.perform(post("/api/v1/search/semantic")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"deployment\",\"topK\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].documentName").value("manual.pdf"))
                .andExpect(jsonPath("$.data[0].similarityScore").value(0.89d));
    }

    @Test
    void semanticSearchMapsQuotaExceededTo429() throws Exception {
        when(semanticSearchService.search(any())).thenThrow(new QuotaExceededException("Quota exceeded"));

        mockMvc.perform(post("/api/v1/search/semantic")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"deployment\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error.code").value("NX-4290"));
    }

    private String token() {
        NexusUserPrincipal principal = new NexusUserPrincipal(
                UUID.randomUUID(), "alex@nexus.ai", "", null, true
        );
        return jwtService.generateAccessToken(principal);
    }
}

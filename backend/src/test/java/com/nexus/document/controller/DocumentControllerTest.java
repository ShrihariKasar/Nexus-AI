package com.nexus.document.controller;

import com.nexus.common.exception.GlobalExceptionHandler;
import com.nexus.common.response.PagedResponse;
import com.nexus.document.dto.DocumentDto;
import com.nexus.document.entity.DocumentStatus;
import com.nexus.document.service.DocumentService;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = DocumentController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtService.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        GlobalExceptionHandler.class,
        DocumentControllerTest.TestPropsConfig.class
})
@ImportAutoConfiguration(SecurityAutoConfiguration.class)
@TestPropertySource(properties = {
        "nexus.security.jwt.secret=nexus-test-secret-key-at-least-32-bytes-long-12345",
        "nexus.security.jwt.issuer=nexus-api",
        "nexus.security.jwt.access-token-expiration=PT15M",
        "nexus.security.jwt.refresh-token-expiration=P7D",
        "nexus.security.cors.allowed-origins=http://localhost:5173",
        "nexus.security.cors.allowed-methods=GET,POST,DELETE",
        "nexus.security.cors.allowed-headers=Authorization,Content-Type",
        "nexus.security.cors.exposed-headers=X-Correlation-ID",
        "nexus.security.cors.allow-credentials=true",
        "nexus.security.cors.max-age=3600",
        "springdoc.api-docs.enabled=false"
})
class DocumentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private DocumentService documentService;

    private String token() {
        return jwtService.generateAccessToken(
                new NexusUserPrincipal(UUID.randomUUID(), "alex@nexus.ai", "", null, true)
        );
    }

    private DocumentDto.Response sampleDoc(UUID docId, UUID kbId, DocumentStatus status) {
        return new DocumentDto.Response(
                docId, "guide.pdf", "guide.pdf", "PDF", "pdf", "application/pdf",
                1024L, "sha256", status, 4, 4, 2, null, kbId, Instant.now(), Instant.now(), Instant.now()
        );
    }

    @Test
    void shouldRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/documents"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("NX-4010"));
    }

    @Test
    void shouldUploadDocumentAndReturn202Accepted() throws Exception {
        UUID docId = UUID.randomUUID();
        UUID kbId = UUID.randomUUID();
        MockMultipartFile file = new MockMultipartFile(
                "file", "guide.pdf", "application/pdf", "pdf-bytes".getBytes(StandardCharsets.UTF_8)
        );
        when(documentService.upload(any(), eq(kbId))).thenReturn(sampleDoc(docId, kbId, DocumentStatus.UPLOADED));

        mockMvc.perform(multipart("/api/v1/documents/upload")
                        .file(file)
                        .param("knowledgeBaseId", kbId.toString())
                        .header("Authorization", "Bearer " + token()))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(docId.toString()))
                .andExpect(jsonPath("$.data.status").value("UPLOADED"));
    }

    @Test
    void shouldListPaginatedDocuments() throws Exception {
        UUID docId = UUID.randomUUID();
        UUID kbId = UUID.randomUUID();
        PagedResponse<DocumentDto.Response> paged = new PagedResponse<>(
                List.of(sampleDoc(docId, kbId, DocumentStatus.PROCESSED)), 0, 20, 1, 1, false, false
        );
        when(documentService.list(eq(kbId), any(), any(), any())).thenReturn(paged);

        mockMvc.perform(get("/api/v1/documents")
                        .param("knowledgeBaseId", kbId.toString())
                        .header("Authorization", "Bearer " + token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.items[0].originalFilename").value("guide.pdf"))
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    void shouldGetDocumentStatusAndRetry() throws Exception {
        UUID docId = UUID.randomUUID();
        UUID kbId = UUID.randomUUID();
        when(documentService.getStatus(docId)).thenReturn(
                new DocumentDto.StatusResponse(
                        docId, DocumentStatus.PROCESSING, 0, 1, null, Instant.now(), Instant.now(), null
                )
        );
        when(documentService.retry(docId)).thenReturn(sampleDoc(docId, kbId, DocumentStatus.UPLOADED));

        mockMvc.perform(get("/api/v1/documents/" + docId + "/status")
                        .header("Authorization", "Bearer " + token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PROCESSING"))
                .andExpect(jsonPath("$.data.retryCount").value(1));

        mockMvc.perform(post("/api/v1/documents/" + docId + "/retry")
                        .header("Authorization", "Bearer " + token()))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.data.status").value("UPLOADED"));
    }

    @Test
    void shouldDownloadAndDeleteDocument() throws Exception {
        UUID docId = UUID.randomUUID();
        when(documentService.download(docId)).thenReturn(
                new DocumentDto.DownloadPayload(
                        "guide.pdf", "application/pdf", 11L,
                        new ByteArrayInputStream("hello-bytes".getBytes(StandardCharsets.UTF_8))
                )
        );

        mockMvc.perform(get("/api/v1/documents/" + docId + "/download")
                        .header("Authorization", "Bearer " + token()))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("attachment;")))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("guide.pdf")))
                .andExpect(content().string("hello-bytes"));

        mockMvc.perform(delete("/api/v1/documents/" + docId)
                        .header("Authorization", "Bearer " + token()))
                .andExpect(status().isNoContent());

        verify(documentService).delete(docId);
    }

    @TestConfiguration
    @EnableConfigurationProperties({JwtProperties.class, CorsProperties.class})
    static class TestPropsConfig {
    }
}

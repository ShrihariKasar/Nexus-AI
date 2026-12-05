package com.nexus.embedding.service;

import com.nexus.embedding.config.GeminiEmbeddingProperties;
import com.nexus.embedding.exception.EmbeddingServiceException;
import com.nexus.embedding.exception.QuotaExceededException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GeminiEmbeddingServiceTest {

    private MockRestServiceServer mockServer;
    private GeminiEmbeddingService service;

    @BeforeEach
    void setUp() {
        GeminiEmbeddingProperties props = new GeminiEmbeddingProperties(
                "test-gemini-key",
                "https://generativelanguage.googleapis.com/v1beta",
                "gemini-embedding-001",
                3,
                2,
                5000,
                5000
        );
        RestClient.Builder builder = RestClient.builder().baseUrl(props.baseUrl());
        mockServer = MockRestServiceServer.bindTo(builder).build();
        service = new GeminiEmbeddingService(props, builder.build());
    }

    @Test
    void embedQueryCallsGeminiEmbedContentWithApiKeyHeader() {
        mockServer.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-embedding-001:embedContent"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "test-gemini-key"))
                .andRespond(withSuccess("{\"embedding\":{\"values\":[0.1,0.2,0.3]}}", MediaType.APPLICATION_JSON));

        float[] vector = service.embedQuery("semantic search query");

        assertThat(vector).containsExactly(0.1f, 0.2f, 0.3f);
        mockServer.verify();
    }

    @Test
    void embedDocumentsBatchesRequestsViaBatchEmbedContents() {
        mockServer.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-embedding-001:batchEmbedContents"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(
                        "{\"embeddings\":[{\"values\":[0.1,0.2,0.3]},{\"values\":[0.4,0.5,0.6]}]}",
                        MediaType.APPLICATION_JSON));

        mockServer.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-embedding-001:batchEmbedContents"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(
                        "{\"embeddings\":[{\"values\":[0.7,0.8,0.9]}]}",
                        MediaType.APPLICATION_JSON));

        List<float[]> vectors = service.embedDocuments(List.of("chunk 1", "chunk 2", "chunk 3"));

        assertThat(vectors).hasSize(3);
        assertThat(vectors.get(2)).containsExactly(0.7f, 0.8f, 0.9f);
        mockServer.verify();
    }

    @Test
    void quotaExceededThrowsNonRetryableQuotaExceptionWithoutRetrying() {
        mockServer.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-embedding-001:embedContent"))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":{\"status\":\"RESOURCE_EXHAUSTED\",\"message\":\"Quota exceeded\"}}"));

        assertThatThrownBy(() -> service.embedQuery("quota test"))
                .isInstanceOf(QuotaExceededException.class)
                .hasMessageContaining("quota exceeded");
        mockServer.verify();
    }

    @Test
    void serverErrorThrowsRetryableEmbeddingException() {
        mockServer.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-embedding-001:embedContent"))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        assertThatThrownBy(() -> service.embedQuery("transient error"))
                .isInstanceOf(EmbeddingServiceException.class)
                .satisfies(ex -> assertThat(((EmbeddingServiceException) ex).isRetryable()).isTrue());
        mockServer.verify();
    }

    @Test
    void blankApiKeyThrowsNonRetryableException() {
        GeminiEmbeddingProperties props = new GeminiEmbeddingProperties(
                "", "https://generativelanguage.googleapis.com/v1beta", "gemini-embedding-001", 3, 2, 5000, 5000
        );
        GeminiEmbeddingService unconfigured = new GeminiEmbeddingService(props, RestClient.builder().build());

        assertThatThrownBy(() -> unconfigured.embedQuery("hello"))
                .isInstanceOf(EmbeddingServiceException.class)
                .satisfies(ex -> assertThat(((EmbeddingServiceException) ex).isRetryable()).isFalse());
    }
}

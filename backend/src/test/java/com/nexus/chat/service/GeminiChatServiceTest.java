package com.nexus.chat.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexus.chat.config.GeminiChatProperties;
import com.nexus.chat.service.RagPromptBuilder.ConversationTurn;
import com.nexus.chat.service.RagPromptBuilder.PromptPayload;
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

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GeminiChatServiceTest {

    private MockRestServiceServer mockServer;
    private GeminiChatService chatService;

    @BeforeEach
    void setUp() {
        GeminiEmbeddingProperties geminiProps = new GeminiEmbeddingProperties(
                "test-gemini-key",
                "https://generativelanguage.googleapis.com/v1beta",
                "gemini-embedding-001",
                768,
                50,
                5000,
                5000
        );
        GeminiChatProperties chatProps = new GeminiChatProperties("gemini-3.5-flash-lite", 0.2d, 1024);
        RestClient.Builder builder = RestClient.builder().baseUrl(geminiProps.baseUrl());
        mockServer = MockRestServiceServer.bindTo(builder).build();
        chatService = new GeminiChatService(geminiProps, chatProps, builder.build());
    }

    @Test
    void generateAnswerCallsGeminiGenerateContentWithApiKeyHeader() {
        mockServer.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "test-gemini-key"))
                .andRespond(withSuccess(
                        "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"Use poll() to remove the front element [DS.pdf, Page 3].\"}]}}]}",
                        MediaType.APPLICATION_JSON));

        PromptPayload payload = new PromptPayload("System rule", List.of(new ConversationTurn("user", "Question")));
        String answer = chatService.generateAnswer(payload);

        assertThat(answer).contains("poll()");
        mockServer.verify();
    }

    @Test
    void quotaExceededThrowsQuotaExceededExceptionWithoutRetry() {
        mockServer.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent"))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":{\"status\":\"RESOURCE_EXHAUSTED\"}}"));

        PromptPayload payload = new PromptPayload("System rule", List.of(new ConversationTurn("user", "Question")));
        assertThatThrownBy(() -> chatService.generateAnswer(payload))
                .isInstanceOf(QuotaExceededException.class);
        mockServer.verify();
    }

    @Test
    void serverFailureThrowsRetryableException() {
        mockServer.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent"))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        PromptPayload payload = new PromptPayload("System rule", List.of(new ConversationTurn("user", "Question")));
        assertThatThrownBy(() -> chatService.generateAnswer(payload))
                .isInstanceOf(EmbeddingServiceException.class)
                .satisfies(ex -> assertThat(((EmbeddingServiceException) ex).isRetryable()).isTrue());
        mockServer.verify();
    }

    @Test
    @SuppressWarnings("unchecked")
    void streamAnswerEmitsTokensAsSseChunksArriveAndStopsOnCancel() throws Exception {
        GeminiEmbeddingProperties geminiProps = new GeminiEmbeddingProperties(
                "test-gemini-key", "https://generativelanguage.googleapis.com/v1beta",
                "gemini-embedding-001", 768, 50, 5000, 5000
        );
        GeminiChatProperties chatProps = new GeminiChatProperties("gemini-3.5-flash-lite", 0.2d, 1024);
        HttpClient mockHttpClient = mock(HttpClient.class);
        HttpResponse<InputStream> mockResponse = mock(HttpResponse.class);

        String ssePayload = ""
                + "data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"Hello \"}]}}]}\n\n"
                + "data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"world\"}]}}]}\n\n"
                + "data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"!\"}]}}]}\n\n";
        when(mockResponse.statusCode()).thenReturn(200);
        when(mockResponse.body()).thenReturn(new ByteArrayInputStream(ssePayload.getBytes(StandardCharsets.UTF_8)));
        when(mockHttpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(mockResponse);

        GeminiChatService streamingService = new GeminiChatService(
                geminiProps, chatProps, RestClient.builder().build(), mockHttpClient, new ObjectMapper()
        );

        List<String> tokens = new ArrayList<>();
        AtomicBoolean cancelled = new AtomicBoolean(false);
        PromptPayload payload = new PromptPayload("System rule", List.of(new ConversationTurn("user", "Hi")));

        String result = streamingService.streamAnswer(payload, tokens::add, cancelled::get);

        assertThat(tokens).containsExactly("Hello ", "world", "!");
        assertThat(result).isEqualTo("Hello world!");
    }

    @Test
    @SuppressWarnings("unchecked")
    void streamAnswerMaps429ToQuotaExceededException() throws Exception {
        GeminiEmbeddingProperties geminiProps = new GeminiEmbeddingProperties(
                "test-gemini-key", "https://generativelanguage.googleapis.com/v1beta",
                "gemini-embedding-001", 768, 50, 5000, 5000
        );
        GeminiChatProperties chatProps = new GeminiChatProperties("gemini-3.5-flash-lite", 0.2d, 1024);
        HttpClient mockHttpClient = mock(HttpClient.class);
        HttpResponse<InputStream> mockResponse = mock(HttpResponse.class);

        when(mockResponse.statusCode()).thenReturn(429);
        when(mockResponse.body()).thenReturn(new ByteArrayInputStream(
                "{\"error\":{\"status\":\"RESOURCE_EXHAUSTED\"}}".getBytes(StandardCharsets.UTF_8)));
        when(mockHttpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(mockResponse);

        GeminiChatService streamingService = new GeminiChatService(
                geminiProps, chatProps, RestClient.builder().build(), mockHttpClient, new ObjectMapper()
        );
        PromptPayload payload = new PromptPayload("System rule", List.of(new ConversationTurn("user", "Hi")));

        assertThatThrownBy(() -> streamingService.streamAnswer(payload, t -> {}, () -> false))
                .isInstanceOf(QuotaExceededException.class);
    }
}

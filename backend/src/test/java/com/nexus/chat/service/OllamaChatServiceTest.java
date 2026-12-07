package com.nexus.chat.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexus.chat.config.OllamaChatProperties;
import com.nexus.chat.service.RagPromptBuilder.ConversationTurn;
import com.nexus.chat.service.RagPromptBuilder.PromptPayload;
import com.nexus.embedding.config.OllamaEmbeddingProperties;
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
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class OllamaChatServiceTest {

    private MockRestServiceServer mockServer;
    private OllamaChatService chatService;

    @BeforeEach
    void setUp() {
        OllamaEmbeddingProperties ollamaProps = new OllamaEmbeddingProperties(
                "http://localhost:11434",
                "nomic-embed-text",
                768,
                50,
                5000,
                5000
        );
        OllamaChatProperties chatProps = new OllamaChatProperties("llama3.2", 0.2d, 1024);
        RestClient.Builder builder = RestClient.builder().baseUrl(ollamaProps.baseUrl());
        mockServer = MockRestServiceServer.bindTo(builder).build();
        chatService = new OllamaChatService(ollamaProps, chatProps, builder.build());
    }

    @Test
    void generateAnswerCallsOllamaChatEndpoint() {
        mockServer.expect(requestTo("http://localhost:11434/api/chat"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(
                        "{\"message\":{\"role\":\"assistant\",\"content\":\"Use poll() to remove the front element [DS.pdf, Page 3].\"},\"done\":true}",
                        MediaType.APPLICATION_JSON));

        PromptPayload payload = new PromptPayload("System rule", List.of(new ConversationTurn("user", "Question")));
        String answer = chatService.generateAnswer(payload);

        assertThat(answer).contains("poll()");
        mockServer.verify();
    }

    @Test
    void rateLimitThrowsQuotaExceededExceptionWithoutRetry() {
        mockServer.expect(requestTo("http://localhost:11434/api/chat"))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        PromptPayload payload = new PromptPayload("System rule", List.of(new ConversationTurn("user", "Question")));
        assertThatThrownBy(() -> chatService.generateAnswer(payload))
                .isInstanceOf(QuotaExceededException.class);
        mockServer.verify();
    }

    @Test
    void serverFailureThrowsRetryableException() {
        mockServer.expect(requestTo("http://localhost:11434/api/chat"))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        PromptPayload payload = new PromptPayload("System rule", List.of(new ConversationTurn("user", "Question")));
        assertThatThrownBy(() -> chatService.generateAnswer(payload))
                .isInstanceOf(EmbeddingServiceException.class)
                .satisfies(ex -> assertThat(((EmbeddingServiceException) ex).isRetryable()).isTrue());
        mockServer.verify();
    }

    @Test
    @SuppressWarnings("unchecked")
    void streamAnswerEmitsTokensAsNdjsonChunksArriveAndStopsOnDone() throws Exception {
        OllamaEmbeddingProperties ollamaProps = new OllamaEmbeddingProperties(
                "http://localhost:11434", "nomic-embed-text", 768, 50, 5000, 5000
        );
        OllamaChatProperties chatProps = new OllamaChatProperties("llama3.2", 0.2d, 1024);
        HttpClient mockHttpClient = mock(HttpClient.class);
        HttpResponse<InputStream> mockResponse = mock(HttpResponse.class);

        String ndjsonPayload = ""
                + "{\"message\":{\"role\":\"assistant\",\"content\":\"Hello \"},\"done\":false}\n"
                + "{\"message\":{\"role\":\"assistant\",\"content\":\"world\"},\"done\":false}\n"
                + "{\"message\":{\"role\":\"assistant\",\"content\":\"!\"},\"done\":true}\n";
        when(mockResponse.statusCode()).thenReturn(200);
        when(mockResponse.body()).thenReturn(new ByteArrayInputStream(ndjsonPayload.getBytes(StandardCharsets.UTF_8)));
        when(mockHttpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(mockResponse);

        OllamaChatService streamingService = new OllamaChatService(
                ollamaProps, chatProps, RestClient.builder().build(), mockHttpClient, new ObjectMapper()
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
        OllamaEmbeddingProperties ollamaProps = new OllamaEmbeddingProperties(
                "http://localhost:11434", "nomic-embed-text", 768, 50, 5000, 5000
        );
        OllamaChatProperties chatProps = new OllamaChatProperties("llama3.2", 0.2d, 1024);
        HttpClient mockHttpClient = mock(HttpClient.class);
        HttpResponse<InputStream> mockResponse = mock(HttpResponse.class);

        when(mockResponse.statusCode()).thenReturn(429);
        when(mockResponse.body()).thenReturn(new ByteArrayInputStream("rate limited".getBytes(StandardCharsets.UTF_8)));
        when(mockHttpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(mockResponse);

        OllamaChatService streamingService = new OllamaChatService(
                ollamaProps, chatProps, RestClient.builder().build(), mockHttpClient, new ObjectMapper()
        );
        PromptPayload payload = new PromptPayload("System rule", List.of(new ConversationTurn("user", "Hi")));

        assertThatThrownBy(() -> streamingService.streamAnswer(payload, t -> {}, () -> false))
                .isInstanceOf(QuotaExceededException.class);
    }
}

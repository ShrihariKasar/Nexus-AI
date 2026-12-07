package com.nexus.chat.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexus.chat.config.OllamaChatProperties;
import com.nexus.chat.service.RagPromptBuilder.ConversationTurn;
import com.nexus.chat.service.RagPromptBuilder.PromptPayload;
import com.nexus.embedding.config.OllamaEmbeddingProperties;
import com.nexus.embedding.exception.EmbeddingServiceException;
import com.nexus.embedding.exception.QuotaExceededException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

@Service
public class OllamaChatService {

    private static final Logger log = LoggerFactory.getLogger(OllamaChatService.class);

    private final OllamaEmbeddingProperties ollamaProperties;
    private final OllamaChatProperties chatProperties;
    private final RestClient restClient;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    @Autowired
    public OllamaChatService(
            OllamaEmbeddingProperties ollamaProperties,
            OllamaChatProperties chatProperties,
            ObjectMapper objectMapper
    ) {
        this(
                ollamaProperties,
                chatProperties,
                createDefaultRestClient(ollamaProperties),
                createDefaultHttpClient(ollamaProperties),
                objectMapper
        );
    }

    OllamaChatService(
            OllamaEmbeddingProperties ollamaProperties,
            OllamaChatProperties chatProperties,
            RestClient restClient
    ) {
        this(
                ollamaProperties,
                chatProperties,
                restClient,
                createDefaultHttpClient(ollamaProperties),
                new ObjectMapper()
        );
    }

    OllamaChatService(
            OllamaEmbeddingProperties ollamaProperties,
            OllamaChatProperties chatProperties,
            RestClient restClient,
            HttpClient httpClient,
            ObjectMapper objectMapper
    ) {
        this.ollamaProperties = ollamaProperties;
        this.chatProperties = chatProperties;
        this.restClient = restClient;
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    private static HttpClient createDefaultHttpClient(OllamaEmbeddingProperties props) {
        return HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(props.connectTimeoutMs()))
                .build();
    }

    private static RestClient createDefaultRestClient(OllamaEmbeddingProperties props) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(props.connectTimeoutMs());
        factory.setReadTimeout(props.readTimeoutMs());
        return RestClient.builder()
                .baseUrl(props.baseUrl())
                .requestFactory(factory)
                .build();
    }

    public String generateAnswer(PromptPayload promptPayload) {
        ChatRequest request = buildRequest(promptPayload, false);

        try {
            ChatResponse response = restClient.post()
                    .uri("/api/chat")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(ChatResponse.class);

            if (response == null || response.message() == null || response.message().content() == null) {
                throw new EmbeddingServiceException("Ollama returned an empty chat response", true);
            }

            String text = response.message().content().trim();
            if (text.isBlank()) {
                throw new EmbeddingServiceException("Ollama returned blank response text", true);
            }
            return text;
        } catch (HttpClientErrorException ex) {
            throw mapClientException(ex);
        } catch (HttpServerErrorException ex) {
            log.warn("Ollama chat server error: HTTP {}", ex.getStatusCode().value());
            throw new EmbeddingServiceException("Local Ollama chat provider is temporarily unavailable", true, ex);
        } catch (ResourceAccessException ex) {
            log.warn("Ollama chat network error: {}", ex.getMessage());
            throw new EmbeddingServiceException(
                    "Unable to reach Ollama at " + ollamaProperties.baseUrl() + ". Ensure Ollama is running.", true, ex);
        }
    }

    public String streamAnswer(
            PromptPayload promptPayload,
            Consumer<String> onToken,
            BooleanSupplier isCancelled
    ) {
        ChatRequest requestPayload = buildRequest(promptPayload, true);
        String bodyJson;
        try {
            bodyJson = objectMapper.writeValueAsString(requestPayload);
        } catch (IOException ex) {
            throw new EmbeddingServiceException("Failed to serialize AI chat request", false, ex);
        }

        String baseUrl = ollamaProperties.baseUrl().endsWith("/")
                ? ollamaProperties.baseUrl().substring(0, ollamaProperties.baseUrl().length() - 1)
                : ollamaProperties.baseUrl();
        URI uri = URI.create(baseUrl + "/api/chat");

        HttpRequest httpRequest = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofMillis(ollamaProperties.readTimeoutMs()))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(bodyJson, StandardCharsets.UTF_8))
                .build();

        try {
            HttpResponse<InputStream> response = httpClient.send(
                    httpRequest, HttpResponse.BodyHandlers.ofInputStream()
            );

            int status = response.statusCode();
            if (status >= 400) {
                String errorBody;
                try (InputStream errStream = response.body()) {
                    errorBody = new String(errStream.readAllBytes(), StandardCharsets.UTF_8);
                }
                throw mapStatusToException(status, errorBody);
            }

            StringBuilder accumulated = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (isCancelled.getAsBoolean()) {
                        break;
                    }
                    String trimmed = line.trim();
                    if (trimmed.isEmpty()) {
                        continue;
                    }
                    ChatResponse chunk = objectMapper.readValue(trimmed, ChatResponse.class);
                    if (chunk.message() != null && chunk.message().content() != null
                            && !chunk.message().content().isEmpty()) {
                        String token = chunk.message().content();
                        accumulated.append(token);
                        onToken.accept(token);
                    }
                    if (Boolean.TRUE.equals(chunk.done())) {
                        break;
                    }
                }
            }

            if (!isCancelled.getAsBoolean() && accumulated.toString().isBlank()) {
                throw new EmbeddingServiceException("Ollama stream returned blank response text", true);
            }
            return accumulated.toString().trim();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new EmbeddingServiceException("AI chat stream interrupted", true, ex);
        } catch (IOException ex) {
            log.warn("Ollama chat streaming network error: {}", ex.getMessage());
            throw new EmbeddingServiceException(
                    "Unable to reach Ollama at " + ollamaProperties.baseUrl() + ". Ensure Ollama is running.", true, ex);
        }
    }

    private ChatRequest buildRequest(PromptPayload promptPayload, boolean stream) {
        List<Message> messages = new ArrayList<>();
        if (promptPayload.systemInstruction() != null && !promptPayload.systemInstruction().isBlank()) {
            messages.add(new Message("system", promptPayload.systemInstruction()));
        }
        for (ConversationTurn turn : promptPayload.turns()) {
            String role = "model".equalsIgnoreCase(turn.role()) ? "assistant" : turn.role();
            messages.add(new Message(role, turn.text()));
        }

        return new ChatRequest(
                chatProperties.model(),
                messages,
                stream,
                new Options(chatProperties.temperature(), chatProperties.maxOutputTokens())
        );
    }

    private RuntimeException mapStatusToException(int status, String body) {
        if (status == 429) {
            log.warn("Ollama chat rate limit exceeded (HTTP {})", status);
            return new QuotaExceededException("Ollama rate limit exceeded. Please wait before retrying.");
        }
        if (status == 404) {
            log.error("Ollama chat model '{}' not found (HTTP 404): {}", chatProperties.model(), body);
            return new EmbeddingServiceException(
                    "Ollama chat model '" + chatProperties.model()
                            + "' not found. Pull it with: ollama pull " + chatProperties.model(), false);
        }
        if (status >= 500) {
            log.warn("Ollama chat server error: HTTP {}", status);
            return new EmbeddingServiceException("Local Ollama chat provider is temporarily unavailable", true);
        }
        log.warn("Ollama chat request rejected (HTTP {})", status);
        return new EmbeddingServiceException("Ollama chat request rejected with HTTP " + status, false);
    }

    private RuntimeException mapClientException(HttpClientErrorException ex) {
        return mapStatusToException(ex.getStatusCode().value(), ex.getResponseBodyAsString());
    }

    record ChatRequest(
            String model,
            List<Message> messages,
            boolean stream,
            Options options
    ) {
    }

    record Options(
            double temperature,
            @JsonProperty("num_predict") int numPredict
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Message(String role, String content) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ChatResponse(Message message, Boolean done) {
    }
}

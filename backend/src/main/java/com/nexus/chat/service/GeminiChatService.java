package com.nexus.chat.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexus.chat.config.GeminiChatProperties;
import com.nexus.chat.service.RagPromptBuilder.PromptPayload;
import com.nexus.embedding.config.GeminiEmbeddingProperties;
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
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.stream.Collectors;

@Service
public class GeminiChatService {

    private static final Logger log = LoggerFactory.getLogger(GeminiChatService.class);

    private final GeminiEmbeddingProperties geminiProperties;
    private final GeminiChatProperties chatProperties;
    private final RestClient restClient;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    @Autowired
    public GeminiChatService(
            GeminiEmbeddingProperties geminiProperties,
            GeminiChatProperties chatProperties,
            ObjectMapper objectMapper
    ) {
        this(
                geminiProperties,
                chatProperties,
                createDefaultRestClient(geminiProperties),
                createDefaultHttpClient(geminiProperties),
                objectMapper
        );
    }

    GeminiChatService(
            GeminiEmbeddingProperties geminiProperties,
            GeminiChatProperties chatProperties,
            RestClient restClient
    ) {
        this(
                geminiProperties,
                chatProperties,
                restClient,
                createDefaultHttpClient(geminiProperties),
                new ObjectMapper()
        );
    }

    GeminiChatService(
            GeminiEmbeddingProperties geminiProperties,
            GeminiChatProperties chatProperties,
            RestClient restClient,
            HttpClient httpClient,
            ObjectMapper objectMapper
    ) {
        this.geminiProperties = geminiProperties;
        this.chatProperties = chatProperties;
        this.restClient = restClient;
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    private static HttpClient createDefaultHttpClient(GeminiEmbeddingProperties props) {
        return HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(props.connectTimeoutMs()))
                .build();
    }

    private static RestClient createDefaultRestClient(GeminiEmbeddingProperties props) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(props.connectTimeoutMs());
        factory.setReadTimeout(props.readTimeoutMs());
        return RestClient.builder()
                .baseUrl(props.baseUrl())
                .requestFactory(factory)
                .build();
    }

    public String generateAnswer(PromptPayload promptPayload) {
        String apiKey = requireApiKey();
        GenerateContentRequest request = buildRequest(promptPayload);

        try {
            GenerateContentResponse response = restClient.post()
                    .uri("/models/{model}:generateContent", chatProperties.model())
                    .header("x-goog-api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(GenerateContentResponse.class);

            if (response == null || response.candidates() == null || response.candidates().isEmpty()) {
                throw new EmbeddingServiceException("Gemini returned an empty chat response", true);
            }

            Candidate first = response.candidates().get(0);
            if (first.content() == null || first.content().parts() == null || first.content().parts().isEmpty()) {
                throw new EmbeddingServiceException("Gemini candidate contained no text parts", true);
            }

            String text = first.content().parts().stream()
                    .map(Part::text)
                    .filter(t -> t != null && !t.isBlank())
                    .collect(Collectors.joining("\n"));

            if (text.isBlank()) {
                throw new EmbeddingServiceException("Gemini returned blank response text", true);
            }
            return text.trim();
        } catch (HttpClientErrorException ex) {
            throw mapClientException(ex);
        } catch (HttpServerErrorException ex) {
            log.warn("Gemini chat server error: HTTP {}", ex.getStatusCode().value());
            throw new EmbeddingServiceException("AI chat provider is temporarily unavailable", true, ex);
        } catch (ResourceAccessException ex) {
            log.warn("Gemini chat network error: {}", ex.getMessage());
            throw new EmbeddingServiceException("Network error contacting AI chat provider", true, ex);
        }
    }

    public String streamAnswer(
            PromptPayload promptPayload,
            Consumer<String> onToken,
            BooleanSupplier isCancelled
    ) {
        String apiKey = requireApiKey();
        GenerateContentRequest requestPayload = buildRequest(promptPayload);
        String bodyJson;
        try {
            bodyJson = objectMapper.writeValueAsString(requestPayload);
        } catch (IOException ex) {
            throw new EmbeddingServiceException("Failed to serialize AI chat request", false, ex);
        }

        String baseUrl = geminiProperties.baseUrl().endsWith("/")
                ? geminiProperties.baseUrl().substring(0, geminiProperties.baseUrl().length() - 1)
                : geminiProperties.baseUrl();
        URI uri = URI.create(baseUrl + "/models/" + chatProperties.model() + ":streamGenerateContent?alt=sse");

        HttpRequest httpRequest = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofMillis(geminiProperties.readTimeoutMs()))
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", apiKey)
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
                    if (!line.startsWith("data:")) {
                        continue;
                    }
                    String json = line.substring(5).trim();
                    if (json.isEmpty() || "[DONE]".equals(json)) {
                        continue;
                    }
                    GenerateContentResponse chunk = objectMapper.readValue(json, GenerateContentResponse.class);
                    if (chunk.candidates() == null || chunk.candidates().isEmpty()) {
                        continue;
                    }
                    Candidate candidate = chunk.candidates().get(0);
                    if (candidate.content() == null || candidate.content().parts() == null) {
                        continue;
                    }
                    for (Part part : candidate.content().parts()) {
                        if (part.text() != null && !part.text().isEmpty()) {
                            accumulated.append(part.text());
                            onToken.accept(part.text());
                        }
                    }
                }
            }

            if (!isCancelled.getAsBoolean() && accumulated.toString().isBlank()) {
                throw new EmbeddingServiceException("Gemini stream returned blank response text", true);
            }
            return accumulated.toString().trim();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new EmbeddingServiceException("AI chat stream interrupted", true, ex);
        } catch (IOException ex) {
            log.warn("Gemini chat streaming network error: {}", ex.getMessage());
            throw new EmbeddingServiceException("Network error contacting AI chat provider", true, ex);
        }
    }

    private static final List<SafetySetting> DEFAULT_SAFETY_SETTINGS = List.of(
            new SafetySetting("HARM_CATEGORY_HARASSMENT", "BLOCK_MEDIUM_AND_ABOVE"),
            new SafetySetting("HARM_CATEGORY_HATE_SPEECH", "BLOCK_MEDIUM_AND_ABOVE"),
            new SafetySetting("HARM_CATEGORY_SEXUALLY_EXPLICIT", "BLOCK_MEDIUM_AND_ABOVE"),
            new SafetySetting("HARM_CATEGORY_DANGEROUS_CONTENT", "BLOCK_MEDIUM_AND_ABOVE")
    );

    private GenerateContentRequest buildRequest(PromptPayload promptPayload) {
        List<Content> contents = promptPayload.turns().stream()
                .map(turn -> new Content(turn.role(), List.of(new Part(turn.text()))))
                .toList();

        return new GenerateContentRequest(
                new SystemInstruction(List.of(new Part(promptPayload.systemInstruction()))),
                contents,
                new GenerationConfig(chatProperties.temperature(), chatProperties.maxOutputTokens()),
                DEFAULT_SAFETY_SETTINGS
        );
    }

    private RuntimeException mapStatusToException(int status, String body) {
        if (status == 429 || (body != null && body.contains("RESOURCE_EXHAUSTED"))) {
            log.warn("Gemini free-tier chat quota exceeded (HTTP {})", status);
            return new QuotaExceededException(
                    "Gemini API free-tier quota exceeded. Please wait before retrying.");
        }
        if (status == 401 || status == 403) {
            log.error("Gemini API chat authentication rejected (HTTP {})", status);
            return new EmbeddingServiceException(
                    "Gemini API authentication failed. Verify GEMINI_API_KEY configuration.", false);
        }
        if (status >= 500) {
            log.warn("Gemini chat server error: HTTP {}", status);
            return new EmbeddingServiceException("AI chat provider is temporarily unavailable", true);
        }
        log.warn("Gemini chat request rejected (HTTP {})", status);
        return new EmbeddingServiceException(
                "Gemini chat request rejected with HTTP " + status, false);
    }

    private RuntimeException mapClientException(HttpClientErrorException ex) {
        int status = ex.getStatusCode().value();
        String body = ex.getResponseBodyAsString();
        if (status == 429 || (body != null && body.contains("RESOURCE_EXHAUSTED"))) {
            log.warn("Gemini free-tier chat quota exceeded (HTTP {})", status);
            return new QuotaExceededException(
                    "Gemini API free-tier quota exceeded. Please wait before retrying.");
        }
        if (status == 401 || status == 403) {
            log.error("Gemini API chat authentication rejected (HTTP {})", status);
            return new EmbeddingServiceException(
                    "Gemini API authentication failed. Verify GEMINI_API_KEY configuration.", false);
        }
        log.warn("Gemini chat request rejected (HTTP {})", status);
        return new EmbeddingServiceException(
                "Gemini chat request rejected with HTTP " + status, false);
    }

    private String requireApiKey() {
        String key = geminiProperties.apiKey();
        if (key == null || key.isBlank()) {
            throw new EmbeddingServiceException(
                    "Gemini API key is not configured. Set GEMINI_API_KEY.", false);
        }
        return key.trim();
    }

    record GenerateContentRequest(
            SystemInstruction systemInstruction,
            List<Content> contents,
            GenerationConfig generationConfig,
            List<SafetySetting> safetySettings
    ) {
    }

    record SafetySetting(String category, String threshold) {
    }

    record SystemInstruction(List<Part> parts) {
    }

    record Content(String role, List<Part> parts) {
    }

    record Part(String text) {
    }

    record GenerationConfig(double temperature, int maxOutputTokens) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record GenerateContentResponse(List<Candidate> candidates) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Candidate(Content content) {
    }
}

package com.nexus.embedding.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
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

import java.util.ArrayList;
import java.util.List;

@Service
public class GeminiEmbeddingService implements EmbeddingService {

    private static final Logger log = LoggerFactory.getLogger(GeminiEmbeddingService.class);

    private final GeminiEmbeddingProperties properties;
    private final RestClient restClient;

    @Autowired
    public GeminiEmbeddingService(GeminiEmbeddingProperties properties) {
        this(properties, createDefaultRestClient(properties));
    }

    GeminiEmbeddingService(GeminiEmbeddingProperties properties, RestClient restClient) {
        this.properties = properties;
        this.restClient = restClient;
    }

    private static RestClient createDefaultRestClient(GeminiEmbeddingProperties properties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(properties.connectTimeoutMs());
        factory.setReadTimeout(properties.readTimeoutMs());
        return RestClient.builder()
                .baseUrl(properties.baseUrl())
                .requestFactory(factory)
                .build();
    }

    @Override
    public float[] embedQuery(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Query text must not be blank");
        }
        String apiKey = requireApiKey();
        String modelPath = normalizeModelPath(properties.embeddingModel());

        EmbedContentRequest request = new EmbedContentRequest(
                modelPath,
                new Content(List.of(new Part(text))),
                properties.embeddingDimension()
        );

        try {
            EmbedContentResponse response = restClient.post()
                    .uri("/models/{model}:embedContent", properties.embeddingModel())
                    .header("x-goog-api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(EmbedContentResponse.class);

            if (response == null || response.embedding() == null || response.embedding().values() == null) {
                throw new EmbeddingServiceException("Gemini embedContent returned an empty embedding payload", true);
            }
            return toValidatedFloatArray(response.embedding().values());
        } catch (HttpClientErrorException ex) {
            throw mapClientException(ex);
        } catch (HttpServerErrorException ex) {
            log.warn("Gemini embedding server error: HTTP {}", ex.getStatusCode().value());
            throw new EmbeddingServiceException("Embedding provider temporarily unavailable", true, ex);
        } catch (ResourceAccessException ex) {
            log.warn("Gemini embedding network error: {}", ex.getMessage());
            throw new EmbeddingServiceException("Network error contacting embedding provider", true, ex);
        }
    }

    @Override
    public List<float[]> embedDocuments(List<String> texts) {
        if (texts == null || texts.isEmpty()) {
            return List.of();
        }
        String apiKey = requireApiKey();
        String modelPath = normalizeModelPath(properties.embeddingModel());
        int batchSize = properties.batchSize();

        List<float[]> results = new ArrayList<>(texts.size());
        for (int start = 0; start < texts.size(); start += batchSize) {
            int end = Math.min(start + batchSize, texts.size());
            List<String> batch = texts.subList(start, end);
            results.addAll(embedBatch(batch, apiKey, modelPath));
        }
        return results;
    }

    @Override
    public String getModelName() {
        return properties.embeddingModel();
    }

    @Override
    public int getEmbeddingDimension() {
        return properties.embeddingDimension();
    }

    private List<float[]> embedBatch(List<String> batch, String apiKey, String modelPath) {
        List<EmbedContentRequest> requests = batch.stream()
                .map(text -> new EmbedContentRequest(
                        modelPath,
                        new Content(List.of(new Part(text != null ? text : ""))),
                        properties.embeddingDimension()
                ))
                .toList();

        BatchEmbedContentsRequest payload = new BatchEmbedContentsRequest(requests);

        try {
            BatchEmbedContentsResponse response = restClient.post()
                    .uri("/models/{model}:batchEmbedContents", properties.embeddingModel())
                    .header("x-goog-api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(BatchEmbedContentsResponse.class);

            if (response == null || response.embeddings() == null || response.embeddings().size() != batch.size()) {
                throw new EmbeddingServiceException(
                        "Gemini batchEmbedContents returned mismatched embedding count", true);
            }

            List<float[]> vectors = new ArrayList<>(batch.size());
            for (EmbeddingValues values : response.embeddings()) {
                vectors.add(toValidatedFloatArray(values != null ? values.values() : null));
            }
            return vectors;
        } catch (HttpClientErrorException ex) {
            throw mapClientException(ex);
        } catch (HttpServerErrorException ex) {
            log.warn("Gemini batch embedding server error: HTTP {}", ex.getStatusCode().value());
            throw new EmbeddingServiceException("Embedding provider temporarily unavailable", true, ex);
        } catch (ResourceAccessException ex) {
            log.warn("Gemini batch embedding network error: {}", ex.getMessage());
            throw new EmbeddingServiceException("Network error contacting embedding provider", true, ex);
        }
    }

    private RuntimeException mapClientException(HttpClientErrorException ex) {
        int status = ex.getStatusCode().value();
        String body = ex.getResponseBodyAsString();
        if (status == 429 || (body != null && body.contains("RESOURCE_EXHAUSTED"))) {
            log.warn("Gemini free-tier quota exceeded (HTTP {})", status);
            return new QuotaExceededException(
                    "Gemini API free-tier quota exceeded. Please wait before retrying.");
        }
        if (status == 401 || status == 403) {
            log.error("Gemini API authentication/authorization rejected (HTTP {})", status);
            return new EmbeddingServiceException(
                    "Gemini API authentication failed. Verify GEMINI_API_KEY configuration.", false);
        }
        log.warn("Gemini embedding client error (HTTP {})", status);
        return new EmbeddingServiceException(
                "Gemini embedding request rejected with HTTP " + status, false);
    }

    private String requireApiKey() {
        String key = properties.apiKey();
        if (key == null || key.isBlank()) {
            throw new EmbeddingServiceException(
                    "Gemini API key is not configured. Set GEMINI_API_KEY.", false);
        }
        return key.trim();
    }

    private float[] toValidatedFloatArray(List<Double> values) {
        if (values == null || values.isEmpty()) {
            throw new EmbeddingServiceException("Gemini returned empty embedding values", false);
        }
        int expected = properties.embeddingDimension();
        if (values.size() != expected) {
            throw new EmbeddingServiceException(
                    "Embedding dimension mismatch: expected " + expected + " but got " + values.size(), false);
        }
        float[] vector = new float[expected];
        for (int i = 0; i < expected; i++) {
            vector[i] = values.get(i).floatValue();
        }
        return vector;
    }

    private static String normalizeModelPath(String model) {
        return model.startsWith("models/") ? model : "models/" + model;
    }

    record EmbedContentRequest(String model, Content content, Integer outputDimensionality) {
    }

    record BatchEmbedContentsRequest(List<EmbedContentRequest> requests) {
    }

    record Content(List<Part> parts) {
    }

    record Part(String text) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record EmbedContentResponse(EmbeddingValues embedding) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record BatchEmbedContentsResponse(List<EmbeddingValues> embeddings) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record EmbeddingValues(List<Double> values) {
    }
}

package com.nexus.embedding.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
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

import java.util.ArrayList;
import java.util.List;

@Service
public class OllamaEmbeddingService implements EmbeddingService {

    private static final Logger log = LoggerFactory.getLogger(OllamaEmbeddingService.class);

    private final OllamaEmbeddingProperties properties;
    private final RestClient restClient;

    @Autowired
    public OllamaEmbeddingService(OllamaEmbeddingProperties properties) {
        this(properties, createDefaultRestClient(properties));
    }

    OllamaEmbeddingService(OllamaEmbeddingProperties properties, RestClient restClient) {
        this.properties = properties;
        this.restClient = restClient;
    }

    private static RestClient createDefaultRestClient(OllamaEmbeddingProperties properties) {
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
        List<float[]> vectors = embedBatch(List.of(text));
        return vectors.get(0);
    }

    @Override
    public List<float[]> embedDocuments(List<String> texts) {
        if (texts == null || texts.isEmpty()) {
            return List.of();
        }
        int batchSize = properties.batchSize();
        List<float[]> results = new ArrayList<>(texts.size());
        for (int start = 0; start < texts.size(); start += batchSize) {
            int end = Math.min(start + batchSize, texts.size());
            List<String> batch = texts.subList(start, end);
            results.addAll(embedBatch(batch));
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

    private List<float[]> embedBatch(List<String> batch) {
        List<String> normalized = batch.stream()
                .map(text -> text != null ? text : "")
                .toList();
        EmbedRequest payload = new EmbedRequest(properties.embeddingModel(), normalized);

        try {
            EmbedResponse response = restClient.post()
                    .uri("/api/embed")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(EmbedResponse.class);

            if (response == null || response.embeddings() == null || response.embeddings().size() != batch.size()) {
                throw new EmbeddingServiceException(
                        "Ollama /api/embed returned mismatched embedding count", true);
            }

            List<float[]> vectors = new ArrayList<>(batch.size());
            for (List<Double> values : response.embeddings()) {
                vectors.add(toValidatedFloatArray(values));
            }
            return vectors;
        } catch (HttpClientErrorException ex) {
            throw mapClientException(ex);
        } catch (HttpServerErrorException ex) {
            log.warn("Ollama embedding server error: HTTP {}", ex.getStatusCode().value());
            throw new EmbeddingServiceException("Local Ollama embedding provider is temporarily unavailable", true, ex);
        } catch (ResourceAccessException ex) {
            log.warn("Ollama embedding network error: {}", ex.getMessage());
            throw new EmbeddingServiceException(
                    "Unable to reach Ollama at " + properties.baseUrl() + ". Ensure Ollama is running.", true, ex);
        }
    }

    private RuntimeException mapClientException(HttpClientErrorException ex) {
        int status = ex.getStatusCode().value();
        if (status == 429) {
            log.warn("Ollama embedding rate limit exceeded (HTTP {})", status);
            return new QuotaExceededException("Ollama embedding rate limit exceeded. Please wait before retrying.");
        }
        if (status == 404) {
            log.error("Ollama embedding model '{}' not found (HTTP 404)", properties.embeddingModel());
            return new EmbeddingServiceException(
                    "Ollama embedding model '" + properties.embeddingModel()
                            + "' not found. Pull it with: ollama pull " + properties.embeddingModel(), false);
        }
        log.warn("Ollama embedding client error (HTTP {})", status);
        return new EmbeddingServiceException(
                "Ollama embedding request rejected with HTTP " + status, false);
    }

    private float[] toValidatedFloatArray(List<Double> values) {
        if (values == null || values.isEmpty()) {
            throw new EmbeddingServiceException("Ollama returned empty embedding values", false);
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

    record EmbedRequest(String model, List<String> input) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record EmbedResponse(List<List<Double>> embeddings) {
    }
}

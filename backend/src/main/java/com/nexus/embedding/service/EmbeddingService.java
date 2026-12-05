package com.nexus.embedding.service;

import java.util.List;

public interface EmbeddingService {

    /**
     * Generates an embedding vector for a search query.
     */
    float[] embedQuery(String text);

    /**
     * Generates embedding vectors for a list of document chunk texts, using batch APIs where supported.
     */
    List<float[]> embedDocuments(List<String> texts);

    /**
     * Returns the configured embedding model identifier.
     */
    String getModelName();

    /**
     * Returns the configured embedding vector dimension.
     */
    int getEmbeddingDimension();
}

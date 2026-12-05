package com.nexus.search.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public final class SemanticSearchDto {

    private SemanticSearchDto() {
    }

    public record Request(
            @NotBlank(message = "Search query must not be blank")
            @Size(max = 2000, message = "Search query must not exceed 2000 characters")
            String query,
            UUID knowledgeBaseId,
            @Min(value = 1, message = "topK must be at least 1")
            @Max(value = 50, message = "topK must not exceed 50")
            Integer topK,
            @DecimalMin(value = "0.0", message = "similarityThreshold must be >= 0.0")
            @DecimalMax(value = "1.0", message = "similarityThreshold must be <= 1.0")
            Double similarityThreshold
    ) {
        public int effectiveTopK() {
            return topK != null ? topK : 5;
        }

        public double effectiveSimilarityThreshold() {
            return similarityThreshold != null ? similarityThreshold : 0.0d;
        }
    }

    public record ResultItem(
            UUID documentId,
            String documentName,
            UUID chunkId,
            String excerpt,
            Integer pageNumber,
            double similarityScore,
            UUID knowledgeBaseId
    ) {
    }
}

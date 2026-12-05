package com.nexus.chat.service;

import com.nexus.chat.dto.ChatDto;
import com.nexus.embedding.service.VectorStoreService.SemanticSearchHit;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CitationService {

    public List<ChatDto.SourceReference> buildCitations(List<SemanticSearchHit> retrievedChunks) {
        if (retrievedChunks == null || retrievedChunks.isEmpty()) {
            return List.of();
        }
        return retrievedChunks.stream()
                .map(hit -> new ChatDto.SourceReference(
                        hit.documentId(),
                        hit.documentName(),
                        hit.chunkId(),
                        hit.pageNumber(),
                        hit.excerpt(),
                        hit.similarityScore()
                ))
                .toList();
    }
}

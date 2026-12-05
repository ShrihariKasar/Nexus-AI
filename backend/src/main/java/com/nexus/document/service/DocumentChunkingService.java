package com.nexus.document.service;

import com.nexus.common.exception.BusinessException;
import com.nexus.document.config.DocumentProperties;
import com.nexus.document.service.DocumentExtractionService.PageSegment;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Service
public class DocumentChunkingService {

    private static final Pattern PARAGRAPH_SPLIT = Pattern.compile("\\n\\s*\\n+");
    private static final Pattern SENTENCE_SPLIT = Pattern.compile("(?<=[.!?])\\s+");

    private final DocumentProperties properties;

    public DocumentChunkingService(DocumentProperties properties) {
        this.properties = properties;
    }

    public List<ChunkPayload> chunk(List<PageSegment> segments) {
        if (segments == null || segments.isEmpty()) {
            return List.of();
        }

        int maxChunkSize = properties.chunkSize();
        int overlap = Math.min(properties.chunkOverlap(), Math.max(0, maxChunkSize - 1));
        int maxChunks = properties.maxChunksPerDocument();

        List<ChunkPayload> results = new ArrayList<>();
        int chunkIndex = 0;

        for (PageSegment segment : segments) {
            if (segment.text() == null || segment.text().isBlank()) {
                continue;
            }
            List<String> segmentChunks = splitIntoChunks(segment.text().trim(), maxChunkSize, overlap);
            for (String chunkText : segmentChunks) {
                if (chunkText.isBlank()) {
                    continue;
                }
                if (chunkIndex >= maxChunks) {
                    throw new BusinessException(
                            "Document exceeds maximum allowed chunks per document (" + maxChunks + ")"
                    );
                }
                results.add(new ChunkPayload(
                        chunkIndex++,
                        chunkText,
                        estimateTokenCount(chunkText),
                        segment.pageNumber()
                ));
            }
        }

        return results;
    }

    private List<String> splitIntoChunks(String text, int maxChunkSize, int overlap) {
        List<String> chunks = new ArrayList<>();
        String[] paragraphs = PARAGRAPH_SPLIT.split(text);
        StringBuilder current = new StringBuilder();

        for (String rawPara : paragraphs) {
            String para = rawPara.trim();
            if (para.isEmpty()) {
                continue;
            }

            if (para.length() <= maxChunkSize) {
                if (!current.isEmpty() && current.length() + 2 + para.length() > maxChunkSize) {
                    String flushed = current.toString().trim();
                    chunks.add(flushed);
                    current = new StringBuilder(tailOverlap(flushed, overlap));
                }
                if (!current.isEmpty()) {
                    current.append("\n\n");
                }
                current.append(para);
            } else {
                if (!current.isEmpty()) {
                    String flushed = current.toString().trim();
                    chunks.add(flushed);
                    current = new StringBuilder(tailOverlap(flushed, overlap));
                }
                String[] sentences = SENTENCE_SPLIT.split(para);
                for (String rawSentence : sentences) {
                    String sentence = rawSentence.trim();
                    if (sentence.isEmpty()) {
                        continue;
                    }
                    if (sentence.length() > maxChunkSize) {
                        if (!current.isEmpty()) {
                            chunks.add(current.toString().trim());
                            current = new StringBuilder();
                        }
                        chunks.addAll(sliceLongText(sentence, maxChunkSize, overlap));
                        continue;
                    }
                    if (!current.isEmpty() && current.length() + 1 + sentence.length() > maxChunkSize) {
                        String flushed = current.toString().trim();
                        chunks.add(flushed);
                        current = new StringBuilder(tailOverlap(flushed, overlap));
                    }
                    if (!current.isEmpty()) {
                        current.append(' ');
                    }
                    current.append(sentence);
                }
            }
        }

        if (!current.isEmpty()) {
            String remaining = current.toString().trim();
            if (!remaining.isEmpty()) {
                chunks.add(remaining);
            }
        }
        return chunks;
    }

    private static List<String> sliceLongText(String text, int maxChunkSize, int overlap) {
        List<String> slices = new ArrayList<>();
        int step = Math.max(1, maxChunkSize - overlap);
        int start = 0;
        while (start < text.length()) {
            int end = Math.min(start + maxChunkSize, text.length());
            slices.add(text.substring(start, end).trim());
            if (end == text.length()) {
                break;
            }
            start += step;
        }
        return slices;
    }

    private static String tailOverlap(String text, int overlap) {
        if (overlap <= 0 || text.isEmpty()) {
            return "";
        }
        if (text.length() <= overlap) {
            return text;
        }
        String tail = text.substring(text.length() - overlap);
        int firstSpace = tail.indexOf(' ');
        if (firstSpace > 0 && firstSpace < tail.length() - 1) {
            return tail.substring(firstSpace + 1).trim();
        }
        return tail.trim();
    }

    /**
     * Estimates token count using standard English subword approximation (~1.3 tokens per word).
     */
    public static int estimateTokenCount(String text) {
        if (text == null || text.isBlank()) {
            return 0;
        }
        String[] words = text.trim().split("\\s+");
        return Math.max(1, (int) Math.ceil(words.length * 1.3));
    }

    public record ChunkPayload(
            int chunkIndex,
            String content,
            int tokenCount,
            Integer pageNumber
    ) {
    }
}

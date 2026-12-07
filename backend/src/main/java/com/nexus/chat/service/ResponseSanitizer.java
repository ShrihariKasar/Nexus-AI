package com.nexus.chat.service;

import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * Sanitizes model-generated chat responses so end users receive only clean,
 * natural-language final answers without JavaScript code, fenced code blocks,
 * script tags, or leaked retrieval prompt markers.
 */
public final class ResponseSanitizer {

    static final String FALLBACK_CLEAN_RESPONSE =
            "I could not generate a clear natural-language answer from the retrieved documents. "
                    + "Please try rephrasing your question.";

    private static final Pattern SCRIPT_TAG_PATTERN =
            Pattern.compile("(?is)<script\\b[^>]*>.*?</script>");
    private static final Pattern UNCLOSED_SCRIPT_TAG_PATTERN =
            Pattern.compile("(?is)<script\\b[^>]*>.*$");
    private static final Pattern FENCED_CODE_BLOCK_PATTERN =
            Pattern.compile("(?s)```[^\\n]*\\n.*?```");
    private static final Pattern UNCLOSED_FENCE_PATTERN =
            Pattern.compile("(?s)```.*$");
    private static final Pattern PROMPT_MARKER_PATTERN =
            Pattern.compile("(?m)^(?:\\[RETRIEVED CONTEXT\\]|\\[END RETRIEVED CONTEXT\\]|--- Source \\d+ \\| .*? ---)\\s*$");
    private static final Pattern MULTI_NEWLINE_PATTERN =
            Pattern.compile("\\n{3,}");

    private ResponseSanitizer() {
    }

    /**
     * Strips code blocks, script tags, and internal prompt markers from a complete answer.
     */
    public static String sanitize(String rawAnswer) {
        if (rawAnswer == null || rawAnswer.isBlank()) {
            return FALLBACK_CLEAN_RESPONSE;
        }

        String cleaned = SCRIPT_TAG_PATTERN.matcher(rawAnswer).replaceAll("");
        cleaned = UNCLOSED_SCRIPT_TAG_PATTERN.matcher(cleaned).replaceAll("");
        cleaned = FENCED_CODE_BLOCK_PATTERN.matcher(cleaned).replaceAll("");
        cleaned = UNCLOSED_FENCE_PATTERN.matcher(cleaned).replaceAll("");
        cleaned = PROMPT_MARKER_PATTERN.matcher(cleaned).replaceAll("");
        cleaned = MULTI_NEWLINE_PATTERN.matcher(cleaned).replaceAll("\n\n").trim();

        return cleaned.isEmpty() ? FALLBACK_CLEAN_RESPONSE : cleaned;
    }

    /**
     * Stateful streaming filter that suppresses fenced code blocks and script tags
     * while forwarding natural-language tokens incrementally.
     */
    public static final class StreamingFilter {
        private static final int LOOKAHEAD = 10;
        private final StringBuilder buffer = new StringBuilder();
        private final Consumer<String> downstream;
        private boolean inCodeFence = false;
        private boolean inScriptTag = false;

        public StreamingFilter(Consumer<String> downstream) {
            this.downstream = downstream;
        }

        public void accept(String token) {
            if (token == null || token.isEmpty()) {
                return;
            }
            buffer.append(token);
            processBuffer(false);
        }

        public void flush() {
            processBuffer(true);
        }

        private void processBuffer(boolean endOfStream) {
            while (buffer.length() > 0) {
                if (inScriptTag) {
                    String lower = buffer.toString().toLowerCase();
                    int endIdx = lower.indexOf("</script>");
                    if (endIdx >= 0) {
                        buffer.delete(0, endIdx + "</script>".length());
                        inScriptTag = false;
                        continue;
                    }
                    if (endOfStream) {
                        buffer.setLength(0);
                    } else if (buffer.length() > LOOKAHEAD) {
                        buffer.delete(0, buffer.length() - LOOKAHEAD);
                    }
                    return;
                }

                if (inCodeFence) {
                    int endIdx = buffer.indexOf("```");
                    if (endIdx >= 0) {
                        buffer.delete(0, endIdx + 3);
                        inCodeFence = false;
                        continue;
                    }
                    if (endOfStream) {
                        buffer.setLength(0);
                    } else if (buffer.length() > 3) {
                        buffer.delete(0, buffer.length() - 3);
                    }
                    return;
                }

                int fenceIdx = buffer.indexOf("```");
                int scriptIdx = indexOfIgnoreCase(buffer, "<script");

                int nextBlockIdx = -1;
                boolean isFence = false;
                if (fenceIdx >= 0 && (scriptIdx < 0 || fenceIdx < scriptIdx)) {
                    nextBlockIdx = fenceIdx;
                    isFence = true;
                } else if (scriptIdx >= 0) {
                    nextBlockIdx = scriptIdx;
                }

                if (nextBlockIdx >= 0) {
                    if (nextBlockIdx > 0) {
                        emit(buffer.substring(0, nextBlockIdx));
                    }
                    if (isFence) {
                        buffer.delete(0, nextBlockIdx + 3);
                        inCodeFence = true;
                    } else {
                        buffer.delete(0, nextBlockIdx + "<script".length());
                        inScriptTag = true;
                    }
                    continue;
                }

                if (endOfStream) {
                    emit(buffer.toString());
                    buffer.setLength(0);
                    return;
                }

                int safeEmitLen = computeSafeEmitLength(buffer);
                if (safeEmitLen <= 0) {
                    return;
                }
                emit(buffer.substring(0, safeEmitLen));
                buffer.delete(0, safeEmitLen);
                return;
            }
        }

        private void emit(String text) {
            if (!text.isEmpty()) {
                downstream.accept(text);
            }
        }

        private static int computeSafeEmitLength(StringBuilder sb) {
            int len = sb.length();
            int keep = 0;
            for (int i = Math.max(0, len - LOOKAHEAD); i < len; i++) {
                char c = sb.charAt(i);
                if (c == '`' || c == '<') {
                    keep = len - i;
                    break;
                }
            }
            return len - keep;
        }

        private static int indexOfIgnoreCase(StringBuilder sb, String target) {
            String lower = sb.toString().toLowerCase();
            return lower.indexOf(target);
        }
    }
}

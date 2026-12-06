package com.nexus.document.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/**
 * Redacts high-confidence leaked credentials and private keys from extracted document
 * text before chunking or sending content to external embedding/LLM APIs.
 */
@Component
public class SensitiveDataGuard {

    private static final Pattern PEM_PRIVATE_KEY = Pattern.compile(
            "-----BEGIN [A-Z0-9 ]*PRIVATE KEY-----[\\s\\S]*?-----END [A-Z0-9 ]*PRIVATE KEY-----"
    );
    private static final Pattern GOOGLE_API_KEY = Pattern.compile("AIza[0-9A-Za-z\\-_]{35}");
    private static final Pattern AWS_ACCESS_KEY = Pattern.compile("\\bAKIA[0-9A-Z]{16}\\b");
    private static final Pattern GENERIC_SK_KEY = Pattern.compile("\\bsk-(?:proj-|live-|test-)?[A-Za-z0-9]{20,}\\b");

    private final boolean enabled;

    public SensitiveDataGuard(@Value("${nexus.documents.redact-secrets:true}") boolean enabled) {
        this.enabled = enabled;
    }

    public String redactSecrets(String text) {
        if (!enabled || text == null || text.isEmpty()) {
            return text;
        }
        String sanitized = PEM_PRIVATE_KEY.matcher(text).replaceAll("[REDACTED_PRIVATE_KEY]");
        sanitized = GOOGLE_API_KEY.matcher(sanitized).replaceAll("[REDACTED_API_KEY]");
        sanitized = AWS_ACCESS_KEY.matcher(sanitized).replaceAll("[REDACTED_AWS_KEY]");
        sanitized = GENERIC_SK_KEY.matcher(sanitized).replaceAll("[REDACTED_SECRET_KEY]");
        return sanitized;
    }
}

package com.nexus.chat.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "nexus.ai.gemini.chat")
public record GeminiChatProperties(
        String model,
        double temperature,
        int maxOutputTokens
) {
    public GeminiChatProperties {
        if (model == null || model.isBlank()) {
            model = "gemini-3.5-flash-lite";
        }
        if (temperature < 0.0d || temperature > 2.0d) {
            temperature = 0.2d;
        }
        if (maxOutputTokens <= 0) {
            maxOutputTokens = 1024;
        }
    }
}

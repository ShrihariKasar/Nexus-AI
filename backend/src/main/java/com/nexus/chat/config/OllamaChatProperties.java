package com.nexus.chat.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "nexus.ai.ollama.chat")
public record OllamaChatProperties(
        String model,
        double temperature,
        int maxOutputTokens
) {
    public OllamaChatProperties {
        if (model == null || model.isBlank()) {
            model = "llama3.2";
        }
        if (temperature < 0.0d || temperature > 2.0d) {
            temperature = 0.2d;
        }
        if (maxOutputTokens <= 0) {
            maxOutputTokens = 1024;
        }
    }
}

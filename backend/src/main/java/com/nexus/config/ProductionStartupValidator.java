package com.nexus.config;

import com.nexus.security.CorsProperties;
import com.nexus.security.JwtProperties;
import com.nexus.security.JwtService;
import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

@Configuration
@Profile("prod")
public class ProductionStartupValidator {

    private static final List<String> DISALLOWED_SECRET_PREFIXES = List.of(
            "nexus-dev-jwt-secret",
            "REPLACE_WITH_",
            "CHANGE_ME_"
    );

    private final Environment environment;
    private final JwtProperties jwtProperties;
    private final CorsProperties corsProperties;

    public ProductionStartupValidator(
            Environment environment,
            JwtProperties jwtProperties,
            CorsProperties corsProperties
    ) {
        this.environment = environment;
        this.jwtProperties = jwtProperties;
        this.corsProperties = corsProperties;
    }

    @PostConstruct
    public void validateProductionConfig() {
        requireNonBlank("spring.datasource.url", "DB_URL");
        requireNonBlank("spring.datasource.username", "DB_USERNAME");
        requireNonBlank("spring.datasource.password", "DB_PASSWORD");
        requireNonBlank("nexus.storage.minio.access-key", "MINIO_ACCESS_KEY");
        requireNonBlank("nexus.storage.minio.secret-key", "MINIO_SECRET_KEY");

        String jwtSecret = jwtProperties.secret();
        if (jwtSecret == null || jwtSecret.isBlank()) {
            throw new IllegalStateException("Production startup aborted: JWT_SECRET must be set.");
        }
        for (String prefix : DISALLOWED_SECRET_PREFIXES) {
            if (jwtSecret.startsWith(prefix)) {
                throw new IllegalStateException("Production startup aborted: JWT_SECRET must not use a dev/placeholder value.");
            }
        }
        if (jwtSecret.getBytes(StandardCharsets.UTF_8).length < JwtService.MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "Production startup aborted: JWT_SECRET must be at least "
                            + JwtService.MIN_SECRET_BYTES + " bytes."
            );
        }

        List<String> origins = corsProperties.allowedOrigins();
        if (origins == null || origins.isEmpty()) {
            throw new IllegalStateException("Production startup aborted: CORS_ALLOWED_ORIGINS must be set.");
        }
        for (String origin : origins) {
            String lower = origin == null ? "" : origin.trim().toLowerCase(Locale.ROOT);
            if (lower.isEmpty() || "*".equals(lower) || lower.contains("localhost") || lower.contains("127.0.0.1")) {
                throw new IllegalStateException(
                        "Production startup aborted: CORS_ALLOWED_ORIGINS contains invalid production origin: " + origin
                );
            }
        }
    }

    private void requireNonBlank(String propertyKey, String envName) {
        String value = environment.getProperty(propertyKey);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Production startup aborted: " + envName + " must be set.");
        }
    }
}

package com.nexus.config;

import com.nexus.security.JwtProperties;
import com.nexus.security.JwtService;
import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;

import java.nio.charset.StandardCharsets;

@Configuration
@Profile("prod")
public class ProductionStartupValidator {

    private final Environment environment;
    private final JwtProperties jwtProperties;

    public ProductionStartupValidator(Environment environment, JwtProperties jwtProperties) {
        this.environment = environment;
        this.jwtProperties = jwtProperties;
    }

    @PostConstruct
    public void validateProductionConfig() {
        requireNonBlank("spring.datasource.url", "DB_URL");
        requireNonBlank("spring.datasource.username", "DB_USERNAME");
        requireNonBlank("spring.datasource.password", "DB_PASSWORD");

        String jwtSecret = jwtProperties.secret();
        if (jwtSecret == null || jwtSecret.isBlank()) {
            throw new IllegalStateException("Production startup aborted: JWT_SECRET must be set.");
        }
        if (jwtSecret.getBytes(StandardCharsets.UTF_8).length < JwtService.MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "Production startup aborted: JWT_SECRET must be at least "
                            + JwtService.MIN_SECRET_BYTES + " bytes."
            );
        }
    }

    private void requireNonBlank(String propertyKey, String envName) {
        String value = environment.getProperty(propertyKey);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Production startup aborted: " + envName + " must be set.");
        }
    }
}

package com.nexus.security;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String VALID_SECRET = "nexus-test-secret-key-at-least-32-bytes-long-12345";

    @Test
    void shouldGenerateAndValidateAccessToken() {
        JwtProperties props = new JwtProperties(VALID_SECRET, "nexus-api", Duration.ofMinutes(15), Duration.ofDays(7));
        JwtService jwtService = new JwtService(props);
        UUID userId = UUID.randomUUID();
        NexusUserPrincipal principal = new NexusUserPrincipal(userId, "user@nexus.ai", "hash", "PLATFORM_USER", true);

        String token = jwtService.generateAccessToken(principal);
        var parsed = jwtService.parseAndValidate(token);

        assertThat(jwtService.isConfigured()).isTrue();
        assertThat(parsed).isPresent();
        assertThat(parsed.get().getUserId()).isEqualTo(userId);
        assertThat(parsed.get().getEmail()).isEqualTo("user@nexus.ai");
        assertThat(parsed.get().getPlatformRole()).isEqualTo("PLATFORM_USER");
    }

    @Test
    void shouldRejectTokenSignedWithDifferentSecret() {
        JwtProperties props1 = new JwtProperties(VALID_SECRET, "nexus-api", Duration.ofMinutes(15), Duration.ofDays(7));
        JwtProperties props2 = new JwtProperties("another-different-secret-key-at-least-32-bytes!", "nexus-api", Duration.ofMinutes(15), Duration.ofDays(7));

        JwtService service1 = new JwtService(props1);
        JwtService service2 = new JwtService(props2);
        NexusUserPrincipal principal = new NexusUserPrincipal(UUID.randomUUID(), "user@nexus.ai", "hash", "USER", true);

        String token = service1.generateAccessToken(principal);

        assertThat(service2.parseAndValidate(token)).isEmpty();
    }

    @Test
    void shouldDisableSigningWhenSecretIsMissingOrTooShort() {
        JwtProperties props = new JwtProperties("short", "nexus-api", Duration.ofMinutes(15), Duration.ofDays(7));
        JwtService jwtService = new JwtService(props);
        NexusUserPrincipal principal = new NexusUserPrincipal(UUID.randomUUID(), "user@nexus.ai", "hash", "USER", true);

        assertThat(jwtService.isConfigured()).isFalse();
        assertThatThrownBy(() -> jwtService.generateAccessToken(principal))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");
    }
}

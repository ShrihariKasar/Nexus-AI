package com.nexus.security;

import com.nexus.common.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = SecurityConfigTest.ProtectedTestController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtService.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        GlobalExceptionHandler.class,
        SecurityConfigTest.TestConfig.class
})
@ImportAutoConfiguration(SecurityAutoConfiguration.class)
@TestPropertySource(properties = {
        "nexus.security.jwt.secret=nexus-test-secret-key-at-least-32-bytes-long-12345",
        "nexus.security.jwt.issuer=nexus-api",
        "nexus.security.jwt.access-token-expiration=PT15M",
        "nexus.security.jwt.refresh-token-expiration=P7D",
        "nexus.security.cors.allowed-origins=http://localhost:5173",
        "nexus.security.cors.allowed-methods=GET,POST",
        "nexus.security.cors.allowed-headers=Authorization,Content-Type",
        "nexus.security.cors.exposed-headers=X-Correlation-ID",
        "nexus.security.cors.allow-credentials=true",
        "nexus.security.cors.max-age=3600",
        "springdoc.api-docs.enabled=false"
})
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Test
    void shouldRejectUnauthenticatedRequestWith401JsonEnvelope() throws Exception {
        mockMvc.perform(get("/api/v1/protected-ping"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("NX-4010"));
    }

    @Test
    void shouldAllowAuthenticatedRequestWithValidJwt() throws Exception {
        NexusUserPrincipal principal = new NexusUserPrincipal(
                UUID.randomUUID(),
                "architect@nexus.ai",
                "hash",
                "PLATFORM_USER",
                true
        );
        String token = jwtService.generateAccessToken(principal);

        mockMvc.perform(get("/api/v1/protected-ping")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Configuration
    @EnableConfigurationProperties({JwtProperties.class, CorsProperties.class})
    static class TestConfig {
        @Bean
        ProtectedTestController protectedTestController() {
            return new ProtectedTestController();
        }
    }

    @RestController
    static class ProtectedTestController {
        @GetMapping("/api/v1/protected-ping")
        String ping() {
            return "pong";
        }
    }
}

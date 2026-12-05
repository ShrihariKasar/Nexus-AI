package com.nexus.auth.service;

import com.nexus.auth.dto.AuthResponse;
import com.nexus.auth.dto.LoginRequest;
import com.nexus.auth.dto.RefreshTokenRequest;
import com.nexus.auth.dto.RegisterRequest;
import com.nexus.auth.entity.RefreshToken;
import com.nexus.auth.mapper.AuthMapper;
import com.nexus.auth.repository.RefreshTokenRepository;
import com.nexus.common.exception.ConflictException;
import com.nexus.common.exception.UnauthorizedException;
import com.nexus.security.JwtProperties;
import com.nexus.security.JwtService;
import com.nexus.user.entity.User;
import com.nexus.user.entity.UserStatus;
import com.nexus.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder(4);
        JwtProperties jwtProps = new JwtProperties(
                "nexus-test-secret-key-at-least-32-bytes-long-12345",
                "nexus-api",
                Duration.ofMinutes(15),
                Duration.ofDays(7)
        );
        jwtService = new JwtService(jwtProps);
        authService = new AuthService(
                userRepository,
                refreshTokenRepository,
                passwordEncoder,
                jwtService,
                new AuthMapper()
        );
    }

    @Test
    void shouldNormalizeEmailHashPasswordAndIssueTokensOnRegister() {
        when(userRepository.existsByEmailIgnoreCase("alex@nexus.ai")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", UUID.randomUUID());
            return saved;
        });

        AuthResponse response = authService.register(new RegisterRequest(
                "Alex Morgan",
                "  Alex@Nexus.AI ",
                "StrongPass1"
        ));

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User persistedUser = userCaptor.getValue();

        assertThat(persistedUser.getEmail()).isEqualTo("alex@nexus.ai");
        assertThat(passwordEncoder.matches("StrongPass1", persistedUser.getPasswordHash())).isTrue();
        assertThat(persistedUser.getPasswordHash()).startsWith("$2");

        ArgumentCaptor<RefreshToken> tokenCaptor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(tokenCaptor.capture());
        assertThat(tokenCaptor.getValue().getTokenHash())
                .isEqualTo(AuthService.sha256Hex(response.refreshToken()));

        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.accessToken()).isNotBlank();
        assertThat(response.user().email()).isEqualTo("alex@nexus.ai");
    }

    @Test
    void shouldThrowConflictOnDuplicateEmailRegistration() {
        when(userRepository.existsByEmailIgnoreCase("alex@nexus.ai")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new RegisterRequest(
                "Alex Morgan",
                "alex@nexus.ai",
                "StrongPass1"
        ))).isInstanceOf(ConflictException.class);
    }

    @Test
    void shouldReturnGenericUnauthorizedOnInvalidPassword() {
        User user = new User("alex@nexus.ai", passwordEncoder.encode("CorrectPass1"), "Alex Morgan", null);
        when(userRepository.findByEmailIgnoreCase("alex@nexus.ai")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(new LoginRequest("alex@nexus.ai", "WrongPass1")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Invalid email or password");
    }

    @Test
    void shouldRejectSuspendedUserLogin() {
        User user = new User("alex@nexus.ai", passwordEncoder.encode("CorrectPass1"), "Alex Morgan", null);
        user.setStatus(UserStatus.SUSPENDED);
        when(userRepository.findByEmailIgnoreCase("alex@nexus.ai")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(new LoginRequest("alex@nexus.ai", "CorrectPass1")))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void shouldRotateRefreshTokenAndRevokePreviousToken() {
        User user = new User("alex@nexus.ai", "hash", "Alex Morgan", null);
        UUID userId = UUID.randomUUID();
        ReflectionTestUtils.setField(user, "id", userId);

        String rawToken = "opaque-refresh-token-1";
        RefreshToken existing = new RefreshToken(user, AuthService.sha256Hex(rawToken), Instant.now().plusSeconds(3600));
        when(refreshTokenRepository.findByTokenHash(AuthService.sha256Hex(rawToken))).thenReturn(Optional.of(existing));

        AuthResponse rotated = authService.refresh(new RefreshTokenRequest(rawToken));

        assertThat(existing.isRevoked()).isTrue();
        assertThat(existing.getReplacedByTokenHash()).isEqualTo(AuthService.sha256Hex(rotated.refreshToken()));
        assertThat(rotated.refreshToken()).isNotEqualTo(rawToken);
        assertThat(rotated.accessToken()).isNotBlank();
    }

    @Test
    void shouldRevokeAllUserTokensWhenRevokedRefreshTokenIsReused() {
        User user = new User("alex@nexus.ai", "hash", "Alex Morgan", null);
        UUID userId = UUID.randomUUID();
        ReflectionTestUtils.setField(user, "id", userId);

        String rawToken = "reused-refresh-token";
        RefreshToken existing = new RefreshToken(user, AuthService.sha256Hex(rawToken), Instant.now().plusSeconds(3600));
        existing.revoke(Instant.now().minusSeconds(60), "some-next-hash");
        when(refreshTokenRepository.findByTokenHash(AuthService.sha256Hex(rawToken))).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> authService.refresh(new RefreshTokenRequest(rawToken)))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("revoked");

        verify(refreshTokenRepository).revokeAllActiveByUserId(eq(userId), any(Instant.class));
    }
}

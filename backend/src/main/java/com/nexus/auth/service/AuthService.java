package com.nexus.auth.service;

import com.nexus.auth.dto.AuthResponse;
import com.nexus.auth.dto.ChangePasswordRequest;
import com.nexus.auth.dto.LoginRequest;
import com.nexus.auth.dto.RefreshTokenRequest;
import com.nexus.auth.dto.RegisterRequest;
import com.nexus.auth.dto.UpdateProfileRequest;
import com.nexus.auth.dto.UserResponse;
import com.nexus.common.exception.BusinessException;
import com.nexus.auth.entity.RefreshToken;
import com.nexus.auth.mapper.AuthMapper;
import com.nexus.auth.repository.RefreshTokenRepository;
import com.nexus.common.exception.ConflictException;
import com.nexus.common.exception.UnauthorizedException;
import com.nexus.security.JwtService;
import com.nexus.security.NexusUserPrincipal;
import com.nexus.security.audit.SecurityAuditLogger;
import com.nexus.user.entity.User;
import com.nexus.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class AuthService {

    private static final int REFRESH_TOKEN_BYTES = 32;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthMapper authMapper;
    private SecurityAuditLogger auditLogger;

    @Autowired(required = false)
    public void setAuditLogger(SecurityAuditLogger auditLogger) {
        this.auditLogger = auditLogger;
    }

    public AuthService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuthMapper authMapper
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authMapper = authMapper;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = User.normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists");
        }

        String hashedPassword = passwordEncoder.encode(request.password());
        User user = new User(normalizedEmail, hashedPassword, request.fullName().trim(), null);
        user.recordLegalConsent(request.termsVersion(), Instant.now());
        user = userRepository.save(user);
        audit("USER_REGISTERED", user.getId(), "termsVersion=" + user.getTermsVersion());

        return issueTokensForUser(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = User.normalizeEmail(request.email());
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }

        if (!user.isActive()) {
            throw new UnauthorizedException("Account is not active");
        }

        user.markLoggedIn(Instant.now());
        user = userRepository.save(user);
        audit("USER_REGISTERED", user.getId(), "termsVersion=" + user.getTermsVersion());

        return issueTokensForUser(user);
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser() {
        NexusUserPrincipal principal = requireAuthenticatedPrincipal();
        User user = userRepository.findById(principal.getUserId())
                .orElseThrow(() -> new UnauthorizedException("Authenticated user not found"));
        return authMapper.toUserResponse(user);
    }

    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {
        String tokenHash = sha256Hex(request.refreshToken().trim());
        RefreshToken existing = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));

        Instant now = Instant.now();
        User user = existing.getUser();

        if (existing.isRevoked()) {
            refreshTokenRepository.revokeAllActiveByUserId(user.getId(), now);
            throw new UnauthorizedException("Refresh token has been revoked");
        }

        if (existing.isExpired(now)) {
            existing.revoke(now, null);
            refreshTokenRepository.save(existing);
            throw new UnauthorizedException("Refresh token has expired");
        }

        if (!user.isActive()) {
            throw new UnauthorizedException("Account is not active");
        }

        String rawNewRefreshToken = generateOpaqueRefreshToken();
        String newRefreshHash = sha256Hex(rawNewRefreshToken);

        existing.revoke(now, newRefreshHash);
        refreshTokenRepository.save(existing);

        RefreshToken replacement = new RefreshToken(
                user,
                newRefreshHash,
                now.plus(jwtService.getRefreshTokenExpiration())
        );
        refreshTokenRepository.save(replacement);

        String accessToken = jwtService.generateAccessToken(toPrincipal(user));
        return AuthResponse.bearer(
                accessToken,
                rawNewRefreshToken,
                jwtService.getAccessTokenExpirationSeconds(),
                authMapper.toUserResponse(user)
        );
    }

    @Transactional
    public UserResponse updateCurrentUserProfile(UpdateProfileRequest request) {
        NexusUserPrincipal principal = requireAuthenticatedPrincipal();
        User user = userRepository.findById(principal.getUserId())
                .orElseThrow(() -> new UnauthorizedException("User not found"));

        user.updateFullName(request.fullName().trim());
        User saved = userRepository.save(user);
        return authMapper.toUserResponse(saved);
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        NexusUserPrincipal principal = requireAuthenticatedPrincipal();
        User user = userRepository.findById(principal.getUserId())
                .orElseThrow(() -> new UnauthorizedException("User not found"));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BusinessException("Current password is incorrect");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BusinessException("New password must be different from the current password");
        }

        user.updatePasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        refreshTokenRepository.revokeAllActiveByUserId(user.getId(), Instant.now());
        audit("PASSWORD_CHANGED", user.getId(), "revokedAllRefreshTokens=true");
    }

    @Transactional(readOnly = true)
    public Map<String, Object> exportCurrentUserData() {
        NexusUserPrincipal principal = requireAuthenticatedPrincipal();
        User user = userRepository.findById(principal.getUserId())
                .orElseThrow(() -> new UnauthorizedException("User not found"));

        Map<String, Object> export = new LinkedHashMap<>();
        export.put("exportedAt", Instant.now());
        export.put("user", authMapper.toUserResponse(user));
        Map<String, Object> consent = new LinkedHashMap<>();
        consent.put("ageConfirmedAt", user.getAgeConfirmedAt());
        consent.put("termsAcceptedAt", user.getTermsAcceptedAt());
        consent.put("privacyAcceptedAt", user.getPrivacyAcceptedAt());
        consent.put("termsVersion", user.getTermsVersion());
        export.put("legalConsent", consent);
        audit("DATA_EXPORTED", user.getId(), "format=json");
        return export;
    }

    @Transactional
    public void deleteCurrentUserAccount() {
        NexusUserPrincipal principal = requireAuthenticatedPrincipal();
        User user = userRepository.findById(principal.getUserId())
                .orElseThrow(() -> new UnauthorizedException("User not found"));

        refreshTokenRepository.revokeAllActiveByUserId(user.getId(), Instant.now());
        user.anonymizeAndDisable(passwordEncoder.encode(UUID.randomUUID().toString()));
        userRepository.save(user);
        audit("ACCOUNT_DELETED", user.getId(), "anonymized=true");
    }

    private void audit(String action, UUID userId, String details) {
        if (auditLogger != null) {
            auditLogger.logEvent(action, userId, details);
        }
    }

    @Transactional
    public void logout(RefreshTokenRequest request) {
        NexusUserPrincipal principal = requireAuthenticatedPrincipal();
        String tokenHash = sha256Hex(request.refreshToken().trim());

        refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
            if (!token.getUser().getId().equals(principal.getUserId())) {
                throw new UnauthorizedException("Refresh token does not belong to current user");
            }
            if (!token.isRevoked()) {
                token.revoke(Instant.now(), null);
                refreshTokenRepository.save(token);
            }
        });
    }

    private AuthResponse issueTokensForUser(User user) {
        String accessToken = jwtService.generateAccessToken(toPrincipal(user));
        String rawRefreshToken = generateOpaqueRefreshToken();
        String refreshHash = sha256Hex(rawRefreshToken);

        RefreshToken refreshToken = new RefreshToken(
                user,
                refreshHash,
                Instant.now().plus(jwtService.getRefreshTokenExpiration())
        );
        refreshTokenRepository.save(refreshToken);

        return AuthResponse.bearer(
                accessToken,
                rawRefreshToken,
                jwtService.getAccessTokenExpirationSeconds(),
                authMapper.toUserResponse(user)
        );
    }

    private NexusUserPrincipal toPrincipal(User user) {
        String roleName = user.getPlatformRole() != null ? user.getPlatformRole().getName() : null;
        return new NexusUserPrincipal(
                user.getId(),
                user.getEmail(),
                user.getPasswordHash(),
                roleName,
                user.isActive()
        );
    }

    private NexusUserPrincipal requireAuthenticatedPrincipal() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof NexusUserPrincipal principal)) {
            throw new UnauthorizedException("Authentication required");
        }
        return principal;
    }

    private static String generateOpaqueRefreshToken() {
        byte[] bytes = new byte[REFRESH_TOKEN_BYTES];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
        }
    }
}

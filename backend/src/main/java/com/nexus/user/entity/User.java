package com.nexus.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "email", nullable = false, unique = true, length = 320)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = 255)
    private String fullName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "platform_role_id")
    private Role platformRole;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private UserStatus status = UserStatus.ACTIVE;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified = false;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    @Column(name = "age_confirmed_at")
    private Instant ageConfirmedAt;

    @Column(name = "terms_accepted_at")
    private Instant termsAcceptedAt;

    @Column(name = "privacy_accepted_at")
    private Instant privacyAcceptedAt;

    @Column(name = "terms_version", length = 32)
    private String termsVersion;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected User() {
    }

    public User(String email, String passwordHash, String fullName, Role platformRole) {
        this.email = normalizeEmail(email);
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.platformRole = platformRole;
        this.status = UserStatus.ACTIVE;
        this.active = true;
    }

    public static String normalizeEmail(String rawEmail) {
        return rawEmail == null ? null : rawEmail.trim().toLowerCase(Locale.ROOT);
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getFullName() {
        return fullName;
    }

    public Role getPlatformRole() {
        return platformRole;
    }

    public UserStatus getStatus() {
        return status;
    }

    public boolean isActive() {
        return active && status == UserStatus.ACTIVE;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public Instant getLastLoginAt() {
        return lastLoginAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setStatus(UserStatus status) {
        this.status = status;
        this.active = (status == UserStatus.ACTIVE);
    }

    public void setActive(boolean active) {
        this.active = active;
        this.status = active ? UserStatus.ACTIVE : UserStatus.DISABLED;
    }

    public void setEmailVerified(boolean emailVerified) {
        this.emailVerified = emailVerified;
    }

    public void markLoggedIn(Instant timestamp) {
        this.lastLoginAt = timestamp;
    }

    public void updateFullName(String fullName) {
        this.fullName = fullName;
    }

    public void updatePasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Instant getAgeConfirmedAt() {
        return ageConfirmedAt;
    }

    public Instant getTermsAcceptedAt() {
        return termsAcceptedAt;
    }

    public Instant getPrivacyAcceptedAt() {
        return privacyAcceptedAt;
    }

    public String getTermsVersion() {
        return termsVersion;
    }

    public void recordLegalConsent(String termsVersion, Instant acceptedAt) {
        this.ageConfirmedAt = acceptedAt;
        this.termsAcceptedAt = acceptedAt;
        this.privacyAcceptedAt = acceptedAt;
        this.termsVersion = (termsVersion != null && !termsVersion.isBlank()) ? termsVersion.trim() : "2026-12";
    }

    public void anonymizeAndDisable(String randomPasswordHash) {
        this.email = "deleted-" + this.id + "@deleted.nexus.local";
        this.fullName = "Deleted User";
        this.passwordHash = randomPasswordHash;
        this.status = UserStatus.DISABLED;
        this.active = false;
        this.emailVerified = false;
    }
}

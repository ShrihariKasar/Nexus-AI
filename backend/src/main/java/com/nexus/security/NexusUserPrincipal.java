package com.nexus.security;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public class NexusUserPrincipal implements UserDetails {

    private final UUID userId;
    private final String email;
    @JsonIgnore
    private final String passwordHash;
    private final String platformRole;
    private final boolean active;
    private final List<GrantedAuthority> authorities;

    public NexusUserPrincipal(
            UUID userId,
            String email,
            String passwordHash,
            String platformRole,
            boolean active
    ) {
        this.userId = userId;
        this.email = email;
        this.passwordHash = passwordHash;
        this.platformRole = platformRole;
        this.active = active;
        this.authorities = (platformRole != null && !platformRole.isBlank())
                ? List.of(new SimpleGrantedAuthority("ROLE_" + platformRole))
                : List.of();
    }

    public UUID getUserId() {
        return userId;
    }

    public String getEmail() {
        return email;
    }

    public String getPlatformRole() {
        return platformRole;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return active;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return active;
    }

    @Override
    public String toString() {
        return "NexusUserPrincipal{userId=" + userId + ", platformRole='" + platformRole + "', active=" + active + '}';
    }
}

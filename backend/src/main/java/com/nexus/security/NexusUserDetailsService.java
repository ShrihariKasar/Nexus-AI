package com.nexus.security;

import com.nexus.user.entity.User;
import com.nexus.user.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NexusUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public NexusUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        String normalizedEmail = User.normalizeEmail(username);
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        String roleName = user.getPlatformRole() != null ? user.getPlatformRole().getName() : null;
        return new NexusUserPrincipal(
                user.getId(),
                user.getEmail(),
                user.getPasswordHash(),
                roleName,
                user.isActive()
        );
    }
}

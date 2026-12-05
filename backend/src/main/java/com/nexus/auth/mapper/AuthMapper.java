package com.nexus.auth.mapper;

import com.nexus.auth.dto.UserResponse;
import com.nexus.user.entity.User;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AuthMapper {

    public UserResponse toUserResponse(User user) {
        List<String> roles = user.getPlatformRole() != null
                ? List.of(user.getPlatformRole().getName())
                : List.of();

        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getStatus(),
                user.isActive(),
                roles,
                user.getCreatedAt()
        );
    }
}

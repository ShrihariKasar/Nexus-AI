package com.nexus.user.repository;

import com.nexus.user.entity.Role;
import com.nexus.user.entity.RoleScope;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, UUID> {

    Optional<Role> findByName(String name);

    List<Role> findAllByScope(RoleScope scope);
}

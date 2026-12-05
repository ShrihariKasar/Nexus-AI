package com.nexus.integration;

import com.nexus.organization.entity.MembershipStatus;
import com.nexus.organization.entity.Organization;
import com.nexus.organization.entity.OrganizationMember;
import com.nexus.organization.repository.OrganizationMemberRepository;
import com.nexus.organization.repository.OrganizationRepository;
import com.nexus.user.entity.Role;
import com.nexus.user.entity.RoleScope;
import com.nexus.user.entity.User;
import com.nexus.user.repository.RoleRepository;
import com.nexus.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class PostgresFoundationIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("pgvector/pgvector:pg17")
            .withDatabaseName("nexus")
            .withUsername("nexus_app")
            .withPassword("nexus_test_pw");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("DB_URL", postgres::getJdbcUrl);
        registry.add("DB_USERNAME", postgres::getUsername);
        registry.add("DB_PASSWORD", postgres::getPassword);
        registry.add("JWT_SECRET", () -> "integration-test-jwt-secret-key-at-least-32-bytes");
    }

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OrganizationRepository organizationRepository;

    @Autowired
    private OrganizationMemberRepository organizationMemberRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void shouldStartContextRunFlywayAndPersistMultiTenantEntities() {
        Role orgAdminRole = roleRepository.saveAndFlush(
                new Role("ORG_ADMIN_TEST", RoleScope.ORGANIZATION, "Organization administrator")
        );
        Role platformRole = roleRepository.saveAndFlush(
                new Role("PLATFORM_USER_TEST", RoleScope.PLATFORM, "Standard platform user")
        );

        User user = userRepository.saveAndFlush(
                new User("founder@nexus.ai", passwordEncoder.encode("StrongPassword!123"), "Founder User", platformRole)
        );
        Organization org = organizationRepository.saveAndFlush(
                new Organization("Acme Knowledge Corp", "acme-knowledge-corp", user)
        );
        OrganizationMember member = organizationMemberRepository.saveAndFlush(
                new OrganizationMember(org, user, orgAdminRole, MembershipStatus.ACTIVE)
        );

        assertThat(member.getId()).isNotNull();
        assertThat(organizationMemberRepository.existsByOrganizationIdAndUserIdAndStatus(
                org.getId(), user.getId(), MembershipStatus.ACTIVE)).isTrue();

        assertThatThrownBy(() -> organizationMemberRepository.saveAndFlush(
                new OrganizationMember(org, user, orgAdminRole, MembershipStatus.ACTIVE)
        )).isInstanceOf(DataIntegrityViolationException.class);
    }
}

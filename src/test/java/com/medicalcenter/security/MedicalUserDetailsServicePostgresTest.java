package com.medicalcenter.security;

import com.medicalcenter.entity.User;
import com.medicalcenter.enums.UserRole;
import com.medicalcenter.repository.RoleRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("postgres")
@Transactional
class MedicalUserDetailsServicePostgresTest {
    @DynamicPropertySource static void isolatedDatabase(DynamicPropertyRegistry registry) {
        String url = System.getenv("DB_URL");
        if (!"jdbc:postgresql://localhost:5432/medical_center_entity_test".equals(url))
            throw new IllegalStateException("Use the isolated medical_center_entity_test database");
        registry.add("spring.datasource.url", () -> url);
    }
    @Autowired EntityManager em;
    @Autowired RoleRepository roles;
    @Autowired MedicalUserDetailsService service;
    @Autowired PasswordEncoder encoder;
    private String hash;
    private DaoAuthenticationProvider provider;

    @BeforeEach void fixtures() {
        hash = encoder.encode("synthetic password");
        for (UserRole role : UserRole.values()) {
            var user = new User("security_" + role.name().toLowerCase(java.util.Locale.ROOT), hash,
                    roles.findByName(role).orElseThrow());
            em.persist(user);
        }
        var inactive = new User("security_inactive", hash, roles.findByName(UserRole.DOCTOR).orElseThrow());
        inactive.setActive(false); em.persist(inactive);
        em.flush(); em.clear();
        provider = new DaoAuthenticationProvider(service);
        provider.setPasswordEncoder(encoder);
    }
    @ParameterizedTest @EnumSource(UserRole.class)
    void loadsRolesFromDatabase(UserRole role) {
        var details = service.loadUserByUsername("security_" + role.name().toLowerCase(java.util.Locale.ROOT));
        assertEquals(java.util.Set.of("ROLE_" + role.name()), details.getAuthorities().stream().map(Object::toString).collect(java.util.stream.Collectors.toSet()));
    }
    @Test void findsNormalizedUsername() { assertEquals("security_admin", service.loadUserByUsername("  SECURITY_ADMIN ").getUsername()); }
    @Test void loadsInactiveUserDisabled() { assertFalse(service.loadUserByUsername("security_inactive").isEnabled()); }
    @Test void reportsMissingUser() { assertThrows(UsernameNotFoundException.class, () -> service.loadUserByUsername("security_missing")); }
    @Test void returnsOriginalBcryptHashWithoutRehashing() {
        var details = service.loadUserByUsername("security_admin");
        assertEquals(hash, details.getPassword());
        assertTrue(details.getPassword().startsWith("{bcrypt}"));
        assertTrue(encoder.matches("synthetic password", details.getPassword()));
    }
    @Test void authenticatesActiveUser() {
        var result = provider.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(" SECURITY_ADMIN ", "synthetic password"));
        assertTrue(result.isAuthenticated());
    }
    @Test void rejectsWrongPassword() {
        assertThrows(BadCredentialsException.class, () -> provider.authenticate(UsernamePasswordAuthenticationToken.unauthenticated("security_admin", "wrong")));
    }
    @Test void rejectsMissingUser() {
        assertThrows(BadCredentialsException.class, () -> provider.authenticate(UsernamePasswordAuthenticationToken.unauthenticated("security_missing", "synthetic password")));
    }
    @Test void rejectsInactiveUser() {
        assertThrows(DisabledException.class, () -> provider.authenticate(UsernamePasswordAuthenticationToken.unauthenticated("security_inactive", "synthetic password")));
    }
}

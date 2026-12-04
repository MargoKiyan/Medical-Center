package com.medicalcenter.security;

import com.medicalcenter.entity.Role;
import com.medicalcenter.entity.User;
import com.medicalcenter.enums.UserRole;
import com.medicalcenter.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MedicalUserDetailsServiceTest {
    private final UserRepository users = mock(UserRepository.class);
    private final MedicalUserDetailsService service = new MedicalUserDetailsService(users, new UsernameNormalizer());

    @ParameterizedTest @EnumSource(UserRole.class)
    void mapsExactlyOneRoleAndPreservesStoredPassword(UserRole role) {
        User user = new User("synthetic_user", "synthetic-hash", new Role(role));
        when(users.findByUsername("synthetic_user")).thenReturn(Optional.of(user));
        var details = service.loadUserByUsername("  SYNTHETIC_USER ");
        assertEquals("synthetic_user", details.getUsername());
        assertEquals("synthetic-hash", details.getPassword());
        assertEquals(java.util.Set.of("ROLE_" + role.name()), details.getAuthorities().stream().map(Object::toString).collect(java.util.stream.Collectors.toSet()));
        assertTrue(details.isEnabled());
        assertFalse(details instanceof com.medicalcenter.entity.User);
    }
    @Test void mapsInactiveUser() {
        User user = new User("inactive", "synthetic-hash", new Role(UserRole.DOCTOR)); user.setActive(false);
        when(users.findByUsername("inactive")).thenReturn(Optional.of(user));
        assertFalse(service.loadUserByUsername("inactive").isEnabled());
    }
    @Test void reportsMissingUser() {
        when(users.findByUsername("missing")).thenReturn(Optional.empty());
        assertThrows(UsernameNotFoundException.class, () -> service.loadUserByUsername("missing"));
    }
}

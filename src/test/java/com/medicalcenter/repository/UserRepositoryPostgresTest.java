package com.medicalcenter.repository;

import com.medicalcenter.entity.*;
import com.medicalcenter.enums.UserRole;
import jakarta.persistence.Persistence;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import static org.junit.jupiter.api.Assertions.*;

class UserRepositoryPostgresTest extends RepositoryPostgresTestSupport {
    @Autowired UserRepository users;
    @Autowired RoleRepository roles;
    @BeforeEach void fixtures() {
        Role role=roles.findByName(UserRole.DOCTOR).orElseThrow();
        User a=new User("repo_alice","synthetic-hash",role);
        User b=new User("repo_bob","synthetic-hash",role); b.setActive(false);
        User c=new User("repo_carla","synthetic-hash",role);
        em.persist(a); em.persist(b); em.persist(c); flushAndClear();
    }
    @Test void findsNormalizedUsername() { assertEquals("repo_alice",users.findByUsername("repo_alice").orElseThrow().getUsername()); assertTrue(users.findByUsername("REPO_ALICE").isEmpty()); }
    @Test void loadsRoleForAuthenticationAfterContextIsCleared() {
        User user=users.findByUsername("repo_alice").orElseThrow();
        assertTrue(Persistence.getPersistenceUtil().isLoaded(user,"role")); em.detach(user);
        assertEquals(UserRole.DOCTOR,user.getRole().getName());
    }
    @Test void checksUsernameExistence() { assertTrue(users.existsByUsername("repo_bob")); assertFalse(users.existsByUsername("repo_absent")); }
    @Test void filtersActiveAndInactiveUsers() {
        var pageable=PageRequest.of(0,10,Sort.by("username").and(Sort.by("id")));
        assertEquals(java.util.List.of("repo_alice","repo_carla"),users.findAllByActive(true,pageable).map(User::getUsername).getContent());
        assertEquals(java.util.List.of("repo_bob"),users.findAllByActive(false,pageable).map(User::getUsername).getContent());
    }
    @Test void paginatesUsersWithDeterministicOrder() {
        var page=users.findAllByActive(true,PageRequest.of(1,1,Sort.by("username").and(Sort.by("id"))));
        assertEquals(2,page.getTotalElements()); assertEquals("repo_carla",page.getContent().getFirst().getUsername());
    }
    @Test void returnsEmptyForMissingUser() { assertTrue(users.findByUsername("not_present").isEmpty()); }
}

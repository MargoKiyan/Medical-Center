package com.medicalcenter.repository;

import com.medicalcenter.enums.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import java.util.Arrays;
import static org.junit.jupiter.api.Assertions.*;

class RoleRepositoryPostgresTest extends RepositoryPostgresTestSupport {
    @Autowired RoleRepository roles;
    @Test void findsAllThreeReferenceRoles() {
        em.clear();
        for (UserRole role:UserRole.values()) assertEquals(role,roles.findByName(role).orElseThrow().getName());
        assertEquals(3,roles.count());
        assertEquals(3,Arrays.stream(UserRole.values()).filter(r->roles.findByName(r).isPresent()).count());
    }
    @Test void nullNameHasNoMatch() { em.clear(); assertTrue(roles.findByName(null).isEmpty()); }
}

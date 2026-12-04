package com.medicalcenter.repository;

import com.medicalcenter.entity.Specialty;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import static org.junit.jupiter.api.Assertions.*;

class SpecialtyRepositoryPostgresTest extends RepositoryPostgresTestSupport {
    @Autowired SpecialtyRepository specialties;
    @BeforeEach void fixtures() { em.persist(new Specialty("AAA Test")); em.persist(new Specialty("ZZZ Test")); flushAndClear(); }
    @Test void findsSpecialtyByName() { assertEquals("Терапія",specialties.findByName("Терапія").orElseThrow().getName()); }
    @Test void testsExistence() { assertTrue(specialties.existsByName("AAA Test")); assertFalse(specialties.existsByName("Absent specialty")); }
    @Test void sortsAllSpecialtiesAccordingToDatabaseCollation() {
        var names=specialties.findAllByOrderByNameAsc().stream().map(Specialty::getName).toList();
        var sorted=em.createNativeQuery("select name from specialties order by name asc",String.class).getResultList();
        assertEquals(sorted,names); assertTrue(names.contains("AAA Test")); assertTrue(names.contains("ZZZ Test"));
    }
    @Test void missingSpecialtyReturnsEmpty() { assertTrue(specialties.findByName("Absent specialty").isEmpty()); }
}

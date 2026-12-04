package com.medicalcenter.entity;

import com.medicalcenter.enums.Gender;
import com.medicalcenter.enums.UserRole;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("postgres")
@Transactional
class EntityPostgresTest {
    @DynamicPropertySource
    static void requireIsolatedDatabase(DynamicPropertyRegistry registry) {
        String url = System.getenv("DB_URL");
        if (!"jdbc:postgresql://localhost:5432/medical_center_entity_test".equals(url)) {
            throw new IllegalStateException("DB_URL must target the isolated medical_center_entity_test database");
        }
        registry.add("spring.datasource.url", () -> url);
    }

    @Autowired EntityManager em;

    @Test void persistsAndReadsMappings() {
        Role role = em.createQuery("select r from Role r where r.name = :name", Role.class)
                .setParameter("name", UserRole.DOCTOR).getSingleResult();
        User user = new User("entity_test", "test-hash", role);
        Specialty specialty = new Specialty("Test specialty");
        specialty.setDescription("Long text: " + "x".repeat(500));
        Patient patient = new Patient("TEST-1", "Test", "Patient", LocalDate.of(1990, 5, 6), "000");
        patient.setGender(Gender.OTHER);
        em.persist(user); em.persist(specialty); em.persist(patient); em.flush();
        Long userId=user.getId(), specialtyId=specialty.getId(), patientId=patient.getId(), roleId=role.getId();
        var userTime=user.getCreatedAt(); var patientTime=patient.getCreatedAt();
        assertNotNull(userTime); assertNotNull(patientTime);
        em.clear();
        User saved=em.find(User.class,userId);
        assertEquals(roleId,saved.getRole().getId());
        assertEquals(UserRole.DOCTOR,saved.getRole().getName());
        assertEquals(userTime,saved.getCreatedAt());
        assertTrue(saved.getActive());
        assertEquals(specialty.getDescription(),em.find(Specialty.class,specialtyId).getDescription());
        Patient loaded=em.find(Patient.class,patientId);
        assertEquals(Gender.OTHER,loaded.getGender());
        assertEquals(LocalDate.of(1990,5,6),loaded.getBirthDate());
        assertEquals(patientTime,loaded.getCreatedAt());
        assertTrue(loaded.getActive());
        assertEquals("OTHER",em.createNativeQuery("select gender from patients where id = :id").setParameter("id",patientId).getSingleResult());
        assertEquals("DOCTOR",em.createNativeQuery("select name from roles where id = :id").setParameter("id",roleId).getSingleResult());
    }
}

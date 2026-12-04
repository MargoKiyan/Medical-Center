package com.medicalcenter.entity;

import com.medicalcenter.enums.UserRole;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.postgresql.util.PSQLException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("postgres")
@Transactional
class DoctorServicePostgresTest {
    @DynamicPropertySource static void isolatedDatabase(DynamicPropertyRegistry registry) {
        String url = System.getenv("DB_URL");
        if (!"jdbc:postgresql://localhost:5432/medical_center_entity_test".equals(url))
            throw new IllegalStateException("Use the isolated medical_center_entity_test database");
        registry.add("spring.datasource.url", () -> url);
    }
    @Autowired EntityManager em;
    @Autowired JdbcTemplate jdbc;
    private Doctor doctor;
    private MedicalService service;
    private Specialty specialty;
    private Role role;

    @BeforeEach void setup() {
        role = em.createQuery("select r from Role r where r.name = :name", Role.class)
                .setParameter("name", UserRole.DOCTOR).getSingleResult();
        specialty = new Specialty("Test specialty 043"); em.persist(specialty);
        doctor = createDoctor("test_doctor_043");
        service = createService("Test service 043");
        em.flush();
    }
    private Doctor createDoctor(String name) {
        User user = new User(name, "test-hash", role); em.persist(user);
        Doctor result = new Doctor(user, specialty, "Test", "Doctor", LocalDate.of(2020,1,1));
        em.persist(result); return result;
    }
    private MedicalService createService(String name) {
        MedicalService result = new MedicalService(name, new BigDecimal("125.50"), 30);
        em.persist(result); return result;
    }
    private DoctorService persistLink() {
        DoctorService link = new DoctorService(doctor, service); em.persist(link); em.flush(); return link;
    }
    @Test void savesAssociationWithEntityManager() {
        DoctorService link = persistLink();
        assertEquals(doctor.getId(), link.getId().getDoctorId());
        assertEquals(service.getId(), link.getId().getServiceId());
        assertEquals(1, jdbc.queryForObject("select count(*) from doctor_services where doctor_id=? and service_id=?", Integer.class, doctor.getId(), service.getId()));
    }
    @Test void findsAssociationByCompositeKeyAfterClear() {
        persistLink(); var key = new DoctorServiceId(doctor.getId(), service.getId()); em.clear();
        assertNotNull(em.find(DoctorService.class, key));
    }
    @Test void associationReferencesDoctor() {
        DoctorServiceId id = persistLink().getId(); Long expected = doctor.getId(); em.clear();
        assertEquals(expected, em.find(DoctorService.class, id).getDoctor().getId());
    }
    @Test void associationReferencesMedicalService() {
        DoctorServiceId id = persistLink().getId(); Long expected = service.getId(); em.clear();
        assertEquals(expected, em.find(DoctorService.class, id).getMedicalService().getId());
    }
    @Test void associationIsActiveByDefault() {
        DoctorServiceId id = persistLink().getId(); em.clear();
        assertTrue(em.find(DoctorService.class, id).getActive());
        assertTrue(jdbc.queryForObject("select is_active from doctor_services where doctor_id=? and service_id=?", Boolean.class, id.getDoctorId(), id.getServiceId()));
    }
    @Test void doctorMayProvideMultipleServices() {
        MedicalService other = createService("Other service 043");
        em.persist(new DoctorService(doctor, service)); em.persist(new DoctorService(doctor, other)); em.flush();
        assertEquals(2, jdbc.queryForObject("select count(*) from doctor_services where doctor_id=?", Integer.class, doctor.getId()));
    }
    @Test void serviceMayBeProvidedByMultipleDoctors() {
        Doctor other = createDoctor("other_doctor_043");
        em.persist(new DoctorService(doctor, service)); em.persist(new DoctorService(other, service)); em.flush();
        assertEquals(2, jdbc.queryForObject("select count(*) from doctor_services where service_id=?", Integer.class, service.getId()));
    }
    @Test void rejectsDuplicateCombinationInDatabase() {
        persistLink();
        assertDbError("23505", "pk_doctor_services", doctor.getId(), service.getId());
    }
    @Test void rejectsMissingDoctorInDatabase() {
        assertDbError("23503", "fk_doctor_services_doctor", Long.MAX_VALUE, service.getId());
    }
    @Test void rejectsMissingMedicalServiceInDatabase() {
        assertDbError("23503", "fk_doctor_services_service", doctor.getId(), Long.MAX_VALUE);
    }
    @Test void deactivatesWithoutDeletingAssociation() {
        DoctorService link = persistLink(); DoctorServiceId id = link.getId();
        link.setActive(false); em.flush(); em.clear();
        DoctorService saved = em.find(DoctorService.class, id);
        assertNotNull(saved); assertFalse(saved.getActive());
        assertEquals(1, jdbc.queryForObject("select count(*) from doctor_services where doctor_id=? and service_id=?", Integer.class, id.getDoctorId(), id.getServiceId()));
    }
    @Test void rejectsParentsWithoutIdentifiers() {
        Doctor transientDoctor = new Doctor(new User("unsaved", "hash", role), specialty, "Test", "Test", LocalDate.of(2020,1,1));
        assertThrows(IllegalArgumentException.class, () -> new DoctorService(transientDoctor, service));
        assertThrows(IllegalArgumentException.class, () -> new DoctorService(doctor, new MedicalService("Transient", BigDecimal.ONE, 10)));
    }
    private void assertDbError(String sqlState, String constraint, Long doctorId, Long serviceId) {
        DataIntegrityViolationException thrown = assertThrows(DataIntegrityViolationException.class,
                () -> jdbc.update("insert into doctor_services(doctor_id,service_id) values (?,?)", doctorId, serviceId));
        Throwable cause = thrown;
        while (cause != null && !(cause instanceof PSQLException)) cause = cause.getCause();
        assertInstanceOf(PSQLException.class, cause);
        PSQLException pg = (PSQLException) cause;
        assertEquals(sqlState, pg.getSQLState()); assertNotNull(pg.getServerErrorMessage());
        assertEquals(constraint, pg.getServerErrorMessage().getConstraint());
    }
}

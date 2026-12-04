package com.medicalcenter.entity;

import com.medicalcenter.enums.UserRole;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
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
import java.time.Instant;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("postgres")
@Transactional
abstract class AppointmentTestSupport {
    @DynamicPropertySource static void isolatedDatabase(DynamicPropertyRegistry registry) {
        String url=System.getenv("DB_URL");
        if (!"jdbc:postgresql://localhost:5432/medical_center_entity_test".equals(url))
            throw new IllegalStateException("Use isolated test database");
        registry.add("spring.datasource.url", () -> url);
    }
    @Autowired EntityManager em;
    @Autowired JdbcTemplate jdbc;
    Role role; User user; Patient patient; Specialty specialty; Doctor doctor; MedicalService service; DoctorService offer;
    final Instant start=Instant.parse("2030-01-02T09:00:00.123456Z");
    final Instant end=Instant.parse("2030-01-02T09:30:00.123456Z");
    @BeforeEach void setup() {
        role=em.createQuery("select r from Role r where r.name=:name",Role.class).setParameter("name",UserRole.DOCTOR).getSingleResult();
        user=new User("appt_test", "hash", role); em.persist(user);
        patient=new Patient("appt-test", "Test", "Patient", LocalDate.of(1990,1,1), "000"); em.persist(patient);
        specialty=new Specialty("Appointment test specialty"); em.persist(specialty);
        doctor=new Doctor(user,specialty,"Test","Doctor",LocalDate.of(2020,1,1)); em.persist(doctor);
        service=new MedicalService("Appointment test service",new BigDecimal("125.50"),30); em.persist(service);
        offer=new DoctorService(doctor,service); em.persist(offer); em.flush();
    }
    Appointment createAppointment() {
        Appointment a=new Appointment(patient,offer,user,start,end,new BigDecimal("125.50")); em.persist(a); em.flush(); return a;
    }
    void dbError(String state,String constraint,Runnable action) {
        var e=assertThrows(DataIntegrityViolationException.class, action::run);
        Throwable c=e; while(c!=null && !(c instanceof PSQLException)) c=c.getCause();
        assertInstanceOf(PSQLException.class,c); var pg=(PSQLException)c;
        assertEquals(state,pg.getSQLState());
        if (constraint!=null) { assertNotNull(pg.getServerErrorMessage()); assertEquals(constraint,pg.getServerErrorMessage().getConstraint()); }
    }
    void insertAppointment(Long patientId, Long doctorId, Long serviceId, Instant a, Instant b, BigDecimal price, String status, String reason) {
        jdbc.update("insert into appointments(patient_id,doctor_id,service_id,created_by,start_at,end_at,price_at_booking,status,cancellation_reason) values (?,?,?,?,?,?,?,?,?)",patientId,doctorId,serviceId,user.getId(),java.sql.Timestamp.from(a),java.sql.Timestamp.from(b),price,status,reason);
    }
}

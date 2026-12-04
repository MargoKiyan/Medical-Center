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
import java.time.LocalTime;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("postgres")
@Transactional
class DoctorEntitiesPostgresTest {
    @DynamicPropertySource
    static void isolatedDatabase(DynamicPropertyRegistry registry) {
        String url = System.getenv("DB_URL");
        if (!"jdbc:postgresql://localhost:5432/medical_center_entity_test".equals(url))
            throw new IllegalStateException("Use the isolated medical_center_entity_test database");
        registry.add("spring.datasource.url", () -> url);
    }

    @Autowired EntityManager em;
    @Autowired JdbcTemplate jdbc;
    private Doctor doctor;
    private User user;
    private Specialty specialty;
    private final LocalDate date = LocalDate.of(2030, 3, 5);

    @BeforeEach void setup() {
        Role role = em.createQuery("select r from Role r where r.name = :name", Role.class)
                .setParameter("name", UserRole.DOCTOR).getSingleResult();
        user = new User("test_doctor_042", "test-hash", role);
        specialty = new Specialty("Test specialty 042");
        em.persist(user); em.persist(specialty);
        doctor = new Doctor(user, specialty, "Test", "Doctor", LocalDate.of(2020, 1, 2));
        doctor.setQualification("x".repeat(500));
        em.persist(doctor); em.flush();
    }

    @Test void savesAndReadsDoctor() {
        Long id = doctor.getId(); em.clear();
        Doctor saved = em.find(Doctor.class, id);
        assertEquals(LocalDate.of(2020, 1, 2), saved.getHireDate());
        assertTrue(saved.getActive()); assertEquals(500, saved.getQualification().length());
    }
    @Test void doctorReferencesUser() {
        Long id=doctor.getId(), userId=user.getId(); em.clear();
        assertEquals(userId, em.find(Doctor.class,id).getUser().getId());
    }
    @Test void doctorReferencesSpecialty() {
        Long id=doctor.getId(), specialtyId=specialty.getId(); em.clear();
        assertEquals(specialtyId, em.find(Doctor.class,id).getSpecialty().getId());
    }
    @Test void rejectsDuplicateDoctorUser() {
        assertDbError("23505", "uq_doctors_user", () -> jdbc.update(
                "insert into doctors(user_id,specialty_id,last_name,first_name,hire_date) values (?,?,?,?,?)",
                user.getId(), specialty.getId(), "Test", "Another", date));
    }
    @Test void savesMedicalServiceAndExactPrice() {
        MedicalService service = new MedicalService("Test service", new BigDecimal("12345678.90"), 30);
        service.setDescription("x".repeat(500)); em.persist(service); em.flush(); Long id=service.getId(); em.clear();
        MedicalService saved=em.find(MedicalService.class,id);
        assertEquals(new BigDecimal("12345678.90"), saved.getPrice());
        assertEquals(30, saved.getDurationMinutes()); assertTrue(saved.getActive());
        assertEquals(500, saved.getDescription().length());
    }
    @Test void rejectsNegativePrice() {
        assertDbError("23514", "chk_services_price", () -> jdbc.update(
                "insert into medical_services(name,price,duration_minutes) values (?,?,?)", "Bad price", new BigDecimal("-0.01"), 30));
    }
    @Test void rejectsZeroDuration() {
        assertDbError("23514", "chk_services_duration", () -> jdbc.update(
                "insert into medical_services(name,price,duration_minutes) values (?,?,?)", "Bad duration", BigDecimal.ONE, 0));
    }
    @Test void savesScheduleWithDateAndTime() {
        DoctorSchedule schedule = new DoctorSchedule(doctor,date,LocalTime.of(9,15,12),LocalTime.of(10,45,13));
        em.persist(schedule); em.flush(); Long id=schedule.getId(), doctorId=doctor.getId(); em.clear();
        DoctorSchedule saved=em.find(DoctorSchedule.class,id);
        assertEquals(date,saved.getWorkDate()); assertEquals(LocalTime.of(9,15,12),saved.getStartTime());
        assertEquals(LocalTime.of(10,45,13),saved.getEndTime()); assertEquals(doctorId,saved.getDoctor().getId());
        assertEquals(0, jdbc.queryForObject("select datetime_precision from information_schema.columns where table_schema='public' and table_name='doctor_schedules' and column_name='start_time'",Integer.class));
    }
    @Test void rejectsReversedWorkingInterval() {
        assertDbError("23514", "chk_schedules_interval", () -> insertSchedule("12:00", "11:00"));
    }
    @Test void rejectsOverlappingSchedules() {
        insertSchedule("09:00", "12:00");
        assertDbError("23P01", "excl_doctor_schedules_overlap", () -> insertSchedule("11:00", "13:00"));
    }
    @Test void acceptsAdjacentSchedules() {
        insertSchedule("09:00", "12:00"); insertSchedule("12:00", "13:00");
        assertEquals(2, jdbc.queryForObject("select count(*) from doctor_schedules where doctor_id=?", Integer.class, doctor.getId()));
    }
    private void insertSchedule(String start, String end) {
        jdbc.update("insert into doctor_schedules(doctor_id,work_date,start_time,end_time) values (?,?,?,?)",
                doctor.getId(), date, LocalTime.parse(start), LocalTime.parse(end));
    }
    private void assertDbError(String sqlState, String constraint, Runnable action) {
        DataIntegrityViolationException thrown = assertThrows(DataIntegrityViolationException.class, action::run);
        Throwable cause=thrown;
        while (cause != null && !(cause instanceof PSQLException)) cause=cause.getCause();
        assertInstanceOf(PSQLException.class,cause);
        PSQLException pg=(PSQLException) cause;
        assertEquals(sqlState,pg.getSQLState());
        assertNotNull(pg.getServerErrorMessage());
        assertEquals(constraint,pg.getServerErrorMessage().getConstraint());
    }
}

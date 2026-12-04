package com.medicalcenter.patient;

import com.medicalcenter.entity.*;
import com.medicalcenter.enums.UserRole;
import jakarta.persistence.EntityManager;
import jakarta.validation.ConstraintViolationException;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.*;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.MOCK, properties={"spring.datasource.hikari.maximum-pool-size=2", "spring.datasource.hikari.minimum-idle=0"})
@ActiveProfiles("postgres") @Transactional
class PatientServicePostgresTest {
    @DynamicPropertySource static void isolated(DynamicPropertyRegistry registry) {
        String url=System.getenv("DB_URL"); if(!"jdbc:postgresql://localhost:5432/medical_center_entity_test".equals(url)) throw new IllegalStateException("Use isolated test database");
        registry.add("spring.datasource.url",()->url);
    }
    @Autowired EntityManager em;
    @Autowired PatientService service;
    private User admin;
    @BeforeEach void setup() {
        var role=em.createQuery("select r from Role r where r.name=:name",Role.class).setParameter("name",UserRole.ADMIN).getSingleResult();
        admin=new User("patient_service_admin","hash",role); em.persist(admin); em.flush();
        authenticate("patient_service_admin","ADMIN");
    }
    @AfterEach void clear() { SecurityContextHolder.clearContext(); }
    private void authenticate(String username,String role) { SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(username,null,List.of(new SimpleGrantedAuthority("ROLE_"+role)))); }
    private PatientInput input(String card) { return new PatientInput(card,"Тестенко","Олена",null,LocalDate.of(1990,1,1),null,"000",null,null); }
    @Test void registersAndReadsAfterClear() {
        var p=service.register(input("PS-1")); em.clear();
        assertEquals("Тестенко",service.get(p.id()).lastName()); assertTrue(p.active());
    }
    @Test void rejectsDuplicateCardUsingDatabaseConstraint() {
        service.register(input("PS-DUP")); em.clear(); assertThrows(DuplicateCardException.class,()->service.register(input("PS-DUP")));
    }
    @Test void rejectsMissingFieldsAndFutureDate() {
        assertThrows(ConstraintViolationException.class,()->service.register(new PatientInput(" ","", "",null, LocalDate.now(ZoneId.of("Europe/Kyiv")).plusDays(1),null,"",null,null)));
    }
    @Test void updatesAndSearchesWithPagination() {
        var a=service.register(input("PS-A")); service.register(input("PS-B"));
        service.update(a.id(),new PatientInput("PS-A","Зміна","Олена",null,LocalDate.of(1990,1,1),null,"111",null,null)); em.clear();
        assertEquals("Зміна",service.byCard("PS-A").lastName());
        assertEquals(1,service.search(null,"змІ",true,0,1,"lastName",false).getTotalElements());
        assertEquals(1,service.search(null,null,true,0,1,"lastName",false).getContent().size());
        assertThrows(IllegalArgumentException.class,()->service.search(null,null,null,0,101,"id",false));
    }
    @Test void archivesRestoresAndKeepsAppointmentAndRecord() {
        var patient=service.register(input("PS-HISTORY"));
        var p=em.find(Patient.class,patient.id());
        var docRole=em.createQuery("select r from Role r where r.name=:name",Role.class).setParameter("name",UserRole.DOCTOR).getSingleResult();
        var du=new User("patient_service_doctor","hash",docRole); em.persist(du);
        var specialty=new Specialty("Patient history specialty"); em.persist(specialty);
        var doctor=new Doctor(du,specialty,"Тест","Лікар",LocalDate.of(2020,1,1)); em.persist(doctor);
        var med=new MedicalService("Patient history service",new BigDecimal("10.00"),30); em.persist(med);
        var offer=new DoctorService(doctor,med); em.persist(offer); em.flush();
        var a=new Appointment(p,offer,admin,Instant.parse("2030-01-02T09:00:00Z"),Instant.parse("2030-01-02T09:30:00Z"),new BigDecimal("10.00")); em.persist(a); em.flush();
        var record=new MedicalRecord(a,"Огляд"); em.persist(record); em.flush(); Long appointmentId=a.getId(),recordId=record.getId();
        assertFalse(service.archive(patient.id()).active()); em.clear();
        assertNotNull(em.find(Appointment.class,appointmentId)); assertNotNull(em.find(MedicalRecord.class,recordId));
        assertTrue(service.restore(patient.id()).active());
    }
    @Test void deniesDoctorAndAllowsReceptionist() {
        var role=em.createQuery("select r from Role r where r.name=:name",Role.class).setParameter("name",UserRole.RECEPTIONIST).getSingleResult();
        em.persist(new User("patient_reception","hash",role));
        var docRole=em.createQuery("select r from Role r where r.name=:name",Role.class).setParameter("name",UserRole.DOCTOR).getSingleResult();
        em.persist(new User("patient_doctor","hash",docRole)); em.flush();
        authenticate("patient_doctor","DOCTOR"); assertThrows(AccessDeniedException.class,()->service.search(null,null,null,0,20,"id",false));
        authenticate("patient_reception","RECEPTIONIST"); assertDoesNotThrow(()->service.search(null,null,null,0,20,"id",false));
    }
}

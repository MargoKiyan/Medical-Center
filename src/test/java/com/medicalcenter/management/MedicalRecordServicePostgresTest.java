package com.medicalcenter.management;

import com.medicalcenter.entity.*;
import com.medicalcenter.enums.*;
import com.medicalcenter.repository.*;
import jakarta.persistence.EntityManager;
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

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.MOCK,properties={"spring.datasource.hikari.maximum-pool-size=2","spring.datasource.hikari.minimum-idle=0","spring.jpa.properties.hibernate.session_factory.statement_inspector=com.medicalcenter.management.ClinicalSqlCapture"})
@ActiveProfiles("postgres") @Transactional
class MedicalRecordServicePostgresTest {
    @DynamicPropertySource static void isolated(DynamicPropertyRegistry r){String url=System.getenv("DB_URL");if(!"jdbc:postgresql://localhost:5432/medical_center_entity_test".equals(url))throw new IllegalStateException("Use isolated test database");r.add("spring.datasource.url",()->url);}
    @Autowired EntityManager em;@Autowired RoleRepository roles;@Autowired MedicalRecordService service;@Autowired VisitHistoryService visits;
    Doctor doctor,other;User account,admin;Patient patient;Appointment appointment,otherAppointment;LocalDate date=LocalDate.of(2032,1,5);
    @BeforeEach void setup(){admin=user("record_admin",UserRole.ADMIN);user("record_reception",UserRole.RECEPTIONIST);account=user("record_doctor",UserRole.DOCTOR);var otherUser=user("record_other",UserRole.DOCTOR);var sp=new Specialty("Record test specialty");em.persist(sp);doctor=new Doctor(account,sp,"Тест","Лікар",date);other=new Doctor(otherUser,sp,"Інший","Лікар",date);em.persist(doctor);em.persist(other);patient=new Patient("RECORD-ONE","Тест","Пацієнт",LocalDate.of(1990,1,1),"000");em.persist(patient);var medical=new MedicalService("Record test service",new BigDecimal("40.00"),30);em.persist(medical);em.flush();var link=new DoctorService(doctor,medical);var link2=new DoctorService(other,medical);em.persist(link);em.persist(link2);appointment=new Appointment(patient,link,admin,Instant.parse("2032-01-05T07:00:00Z"),Instant.parse("2032-01-05T07:30:00Z"),new BigDecimal("40.00"));appointment.setStatus(AppointmentStatus.IN_PROGRESS);otherAppointment=new Appointment(patient,link2,admin,Instant.parse("2032-01-05T08:00:00Z"),Instant.parse("2032-01-05T08:30:00Z"),new BigDecimal("40.00"));otherAppointment.setStatus(AppointmentStatus.IN_PROGRESS);em.persist(appointment);em.persist(otherAppointment);em.flush();auth("record_doctor",UserRole.DOCTOR);}
    User user(String name,UserRole role){var u=new User(name,"hash",roles.findByName(role).orElseThrow());em.persist(u);return u;}
    void auth(String name,UserRole role){SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(name,null,List.of(new SimpleGrantedAuthority("ROLE_"+role.name()))));}
    MedicalRecordService.Complete input(){return new MedicalRecordService.Complete("синтетичні скарги",null,"синтетичні результати","тестовий діагноз",null,null);}
    @AfterEach void clear(){SecurityContextHolder.clearContext();}
    @Test void completesAtomicallyWithoutChangingBooking(){var id=appointment.getId();var start=appointment.getStartAt();var end=appointment.getEndAt();var result=service.complete(id,input());em.flush();em.clear();var saved=em.find(Appointment.class,id);assertEquals(AppointmentStatus.COMPLETED,saved.getStatus());assertEquals(start,saved.getStartAt());assertEquals(end,saved.getEndAt());assertEquals(new BigDecimal("40.00"),saved.getPriceAtBooking());assertEquals("record_admin",saved.getCreatedBy().getUsername());assertEquals("синтетичні результати",em.find(MedicalRecord.class,result.id()).getExaminationResults());assertEquals(1L,em.createQuery("select count(m) from MedicalRecord m where m.appointment.id=:id",Long.class).setParameter("id",id).getSingleResult());}
    @Test void rejectsBlankExamination(){assertThrows(jakarta.validation.ConstraintViolationException.class,()->service.complete(appointment.getId(),new MedicalRecordService.Complete(null,null,"  ",null,null,null)));assertEquals(AppointmentStatus.IN_PROGRESS,appointment.getStatus());}
    @Test void rejectsOversizedFields(){assertThrows(jakarta.validation.ConstraintViolationException.class,()->service.complete(appointment.getId(),new MedicalRecordService.Complete(null,null,"x".repeat(20001),null,null,null)));}
    @Test void rejectsWrongStatus(){appointment.setStatus(AppointmentStatus.ARRIVED);em.flush();assertEquals(409,assertThrows(ManagementException.class,()->service.complete(appointment.getId(),input())).status());}
    @Test void rejectsCancelledAndNoShow(){appointment.setStatus(AppointmentStatus.CANCELLED);appointment.setCancellationReason("тест");em.flush();assertEquals(409,assertThrows(ManagementException.class,()->service.complete(appointment.getId(),input())).status());}
    @Test void rejectsRepeatedCompletion(){service.complete(appointment.getId(),input());assertEquals(409,assertThrows(ManagementException.class,()->service.complete(appointment.getId(),input())).status());}
    @Test void doctorCannotCompleteOrReadOtherRecord(){auth("record_other",UserRole.DOCTOR);var foreign=service.complete(otherAppointment.getId(),input());auth("record_doctor",UserRole.DOCTOR);assertEquals(404,assertThrows(ManagementException.class,()->service.get(foreign.id())).status());assertEquals(404,assertThrows(ManagementException.class,()->service.byAppointment(otherAppointment.getId())).status());assertEquals(404,assertThrows(ManagementException.class,()->service.complete(otherAppointment.getId(),input())).status());}
    @Test void doctorSeesOnlyOwnRecordsForSamePatient(){service.complete(appointment.getId(),input());auth("record_other",UserRole.DOCTOR);service.complete(otherAppointment.getId(),input());auth("record_doctor",UserRole.DOCTOR);var page=service.search(patient.getId(),Instant.parse("2032-01-05T00:00:00Z"),Instant.parse("2032-01-06T00:00:00Z"),0,20);assertEquals(1,page.getTotalElements());assertEquals(appointment.getId(),page.getContent().getFirst().appointmentId());}
    @Test void inactiveDoctorProfileCannotComplete(){doctor.setActive(false);em.flush();assertThrows(AccessDeniedException.class,()->service.complete(appointment.getId(),input()));}
    @Test void inactiveAccountCannotComplete(){account.setActive(false);em.flush();assertThrows(AccessDeniedException.class,()->service.complete(appointment.getId(),input()));}
    @Test void adminsAndReceptionistsCannotReadClinicalData(){var record=service.complete(appointment.getId(),input());auth("record_admin",UserRole.ADMIN);assertThrows(AccessDeniedException.class,()->service.get(record.id()));auth("record_reception",UserRole.RECEPTIONIST);assertThrows(AccessDeniedException.class,()->service.byAppointment(appointment.getId()));}
    @Test void administrativeHistoryHasOnlyNonclinicalProjection(){service.complete(appointment.getId(),input());auth("record_admin",UserRole.ADMIN);var rows=visits.list(patient.getId(),0,20);assertEquals(2,rows.getTotalElements());var row=rows.stream().filter(r->r.appointmentId().equals(appointment.getId())).findFirst().orElseThrow();assertTrue(row.hasMedicalRecord());assertEquals(AppointmentStatus.COMPLETED,row.status());assertTrue(java.util.Arrays.stream(VisitHistoryService.Info.class.getRecordComponents()).noneMatch(c->List.of("complaints","anamnesis","examinationResults","diagnosis","recommendations","notes").contains(c.getName())));}
    @Test void administrativeHistoryDoesNotSelectClinicalColumns(){service.complete(appointment.getId(),input());auth("record_admin",UserRole.ADMIN);ClinicalSqlCapture.clear();visits.list(patient.getId(),0,20);var sql=ClinicalSqlCapture.queries().stream().filter(q->q.toLowerCase(java.util.Locale.ROOT).contains("medical_records")).findFirst().orElseThrow().toLowerCase(java.util.Locale.ROOT);assertFalse(sql.contains("complaints"));assertFalse(sql.contains("anamnesis"));assertFalse(sql.contains("examination_results"));assertFalse(sql.contains("diagnosis"));assertFalse(sql.contains("recommendations"));assertFalse(sql.contains("notes"));}
    @Test void noShowCannotBeCompleted(){appointment.setStatus(AppointmentStatus.NO_SHOW);em.flush();assertEquals(409,assertThrows(ManagementException.class,()->service.complete(appointment.getId(),input())).status());}
    @Test void inputAndOutputDoNotPrintClinicalText(){assertFalse(input().toString().contains("синтетичні"));var info=service.complete(appointment.getId(),input());assertFalse(info.toString().contains("синтетичні"));}
}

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

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.MOCK,properties={"spring.datasource.hikari.maximum-pool-size=2","spring.datasource.hikari.minimum-idle=0"})
@ActiveProfiles("postgres") @Transactional
class AppointmentServicePostgresTest {
    @DynamicPropertySource static void isolated(DynamicPropertyRegistry r){String url=System.getenv("DB_URL");if(!"jdbc:postgresql://localhost:5432/medical_center_entity_test".equals(url))throw new IllegalStateException("Use isolated test database");r.add("spring.datasource.url",()->url);}
    @Autowired EntityManager em;@Autowired RoleRepository roles;@Autowired AppointmentService service;
    Doctor doctor,other;Patient patient,otherPatient;MedicalService medical;DoctorService link;LocalDate date=LocalDate.of(2032,1,5);
    @BeforeEach void setup(){
        var admin=user("appt_admin",UserRole.ADMIN);var doctorUser=user("appt_doctor",UserRole.DOCTOR);var otherUser=user("appt_other_doctor",UserRole.DOCTOR);user("appt_reception",UserRole.RECEPTIONIST);
        var sp=new Specialty("Appointment specialty");em.persist(sp);doctor=new Doctor(doctorUser,sp,"Лікар","Перший",date);other=new Doctor(otherUser,sp,"Лікар","Другий",date);em.persist(doctor);em.persist(other);
        patient=new Patient("APPT-ONE","Пацієнт","Перший",LocalDate.of(1990,1,1),"000");otherPatient=new Patient("APPT-TWO","Пацієнт","Другий",LocalDate.of(1991,1,1),"001");em.persist(patient);em.persist(otherPatient);
        medical=new MedicalService("Appointment service",new BigDecimal("120.50"),30);em.persist(medical);em.flush();link=new DoctorService(doctor,medical);em.persist(link);em.persist(new DoctorService(other,medical));
        em.persist(new DoctorSchedule(doctor,date,LocalTime.of(9,0),LocalTime.of(12,0)));em.persist(new DoctorSchedule(doctor,date,LocalTime.of(13,0),LocalTime.of(18,0)));em.persist(new DoctorSchedule(other,date,LocalTime.of(9,0),LocalTime.of(18,0)));em.flush();auth("appt_admin",UserRole.ADMIN);
    }
    private User user(String name,UserRole role){var u=new User(name,"hash",roles.findByName(role).orElseThrow());em.persist(u);return u;}
    private void auth(String name,UserRole role){SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(name,null,List.of(new SimpleGrantedAuthority("ROLE_"+role.name()))));}
    @AfterEach void clear(){SecurityContextHolder.clearContext();}
    private LocalDateTime at(int hour,int minute){return date.atTime(hour,minute);}
    private AppointmentService.Info book(Patient p,Doctor d,int hour,int minute){return service.create(new AppointmentService.Create(p.getId(),d.getId(),medical.getId(),at(hour,minute),"тест"));}
    @Test void booksAndFreezesPriceDurationAndCreator(){var a=book(patient,doctor,9,0);em.flush();em.clear();var stored=em.find(Appointment.class,a.id());assertEquals(new BigDecimal("120.50"),stored.getPriceAtBooking());assertEquals(Duration.ofMinutes(30),Duration.between(stored.getStartAt(),stored.getEndAt()));assertEquals("appt_admin",stored.getCreatedBy().getUsername());assertEquals(AppointmentStatus.SCHEDULED,stored.getStatus());}
    @Test void permitsAdjacentBookings(){book(patient,doctor,9,0);book(patient,doctor,9,30);assertEquals(2,service.search(doctor.getId(),null,null,null,null,null,0,20,"startAt",false).getTotalElements());}
    @Test void rejectsDoctorConflict(){book(patient,doctor,9,0);assertThrows(ManagementException.class,()->book(otherPatient,doctor,9,15));}
    @Test void rejectsPatientConflictAcrossDoctors(){book(patient,doctor,9,0);assertThrows(ManagementException.class,()->book(patient,other,9,15));}
    @Test void rejectsBreakAndOutsideSchedule(){assertThrows(ManagementException.class,()->book(patient,doctor,11,45));assertThrows(ManagementException.class,()->book(patient,doctor,8,0));}
    @Test void rejectsInactivePatient(){patient.setActive(false);em.flush();assertThrows(ManagementException.class,()->book(patient,doctor,9,0));}
    @Test void rejectsInactiveDoctor(){doctor.setActive(false);em.flush();assertThrows(ManagementException.class,()->book(patient,doctor,9,0));}
    @Test void rejectsInactiveService(){medical.setActive(false);em.flush();assertThrows(ManagementException.class,()->book(patient,doctor,9,0));}
    @Test void rejectsInactiveAssignment(){link.setActive(false);em.flush();assertThrows(ManagementException.class,()->book(patient,doctor,9,0));}
    @Test void cancelledBookingReleasesTime(){var a=book(patient,doctor,9,0);service.cancel(a.id(),new AppointmentService.Cancel("Помилка"));assertDoesNotThrow(()->book(otherPatient,doctor,9,0));}
    @Test void availabilityIncludesQuarterHourOnlyAndExcludesConflicts(){book(patient,doctor,9,0);var slots=service.availability(doctor.getId(),medical.getId(),patient.getId(),date).slots();assertFalse(slots.contains(at(9,0)));assertTrue(slots.contains(at(9,30)));assertFalse(slots.contains(at(11,45)));assertTrue(slots.stream().allMatch(t->t.getMinute()%15==0));}
    @Test void reschedulePreservesPriceDurationAuthorAndIdentity(){var a=book(patient,doctor,9,0);medical.setPrice(new BigDecimal("999.00"));medical.setDurationMinutes(60);em.flush();var result=service.reschedule(a.id(),new AppointmentService.Reschedule(at(10,0)));assertEquals(a.id(),result.id());assertEquals(new BigDecimal("120.50"),result.priceAtBooking());assertEquals(Duration.ofMinutes(30),Duration.between(result.startAt(),result.endAt()));assertEquals("appt_admin",em.find(Appointment.class,a.id()).getCreatedBy().getUsername());assertEquals(30,service.rescheduleAvailability(a.id(),date).durationMinutes());}
    @Test void cancellationReasonRequired(){var a=book(patient,doctor,9,0);assertThrows(jakarta.validation.ConstraintViolationException.class,()->service.cancel(a.id(),new AppointmentService.Cancel("  ")));}
    @Test void receptionistCanArriveAndCancel(){var a=book(patient,doctor,9,0);auth("appt_reception",UserRole.RECEPTIONIST);assertEquals(AppointmentStatus.ARRIVED,service.arrive(a.id()).status());assertEquals(AppointmentStatus.CANCELLED,service.cancel(a.id(),new AppointmentService.Cancel("Причина")).status());}
    @Test void permitsMicrosecondPrecisionWithoutRounding() {var t=at(9,0).withNano(123456000);var a=service.create(new AppointmentService.Create(patient.getId(),doctor.getId(),medical.getId(),t,null));em.flush();em.clear();assertEquals(123456000,em.find(Appointment.class,a.id()).getStartAt().getNano());}
    @Test void rejectsNonexistentAndAmbiguousKyivTime() {var spring=LocalDate.of(2032,3,1).with(java.time.temporal.TemporalAdjusters.lastInMonth(DayOfWeek.SUNDAY));var autumn=LocalDate.of(2032,10,1).with(java.time.temporal.TemporalAdjusters.lastInMonth(DayOfWeek.SUNDAY));assertThrows(IllegalArgumentException.class,()->service.create(new AppointmentService.Create(patient.getId(),doctor.getId(),medical.getId(),spring.atTime(3,30),null)));assertThrows(IllegalArgumentException.class,()->service.create(new AppointmentService.Create(patient.getId(),doctor.getId(),medical.getId(),autumn.atTime(3,30),null)));}
    @Test void noShowAfterEndReleasesTime() {var admin=em.createQuery("select u from User u where u.username=:n",User.class).setParameter("n","appt_admin").getSingleResult();var start=Instant.parse("2020-01-05T07:00:00Z");var a=new Appointment(patient,link,admin,start,start.plusSeconds(1800),new BigDecimal("120.50"));em.persist(a);em.flush();assertEquals(AppointmentStatus.NO_SHOW,service.noShow(a.getId()).status());}
    @Test void noShowBeforeEndRejected(){var a=book(patient,doctor,9,0);assertThrows(ManagementException.class,()->service.noShow(a.id()));}
    @Test void doctorMayStartOwnArrivedButCannotBook(){var a=book(patient,doctor,9,0);service.arrive(a.id());auth("appt_doctor",UserRole.DOCTOR);assertEquals(AppointmentStatus.IN_PROGRESS,service.start(a.id()).status());assertThrows(AccessDeniedException.class,()->book(patient,doctor,10,0));}
    @Test void doctorCannotViewOrStartAnotherDoctorsAppointment(){var a=book(patient,other,9,0);service.arrive(a.id());auth("appt_doctor",UserRole.DOCTOR);assertThrows(AccessDeniedException.class,()->service.get(a.id()));assertThrows(AccessDeniedException.class,()->service.start(a.id()));}
    @Test void cancelledAppointmentCannotBeReopened(){var a=book(patient,doctor,9,0);service.cancel(a.id(),new AppointmentService.Cancel("Причина"));assertThrows(ManagementException.class,()->service.arrive(a.id()));}
    @Test void rejectsExcessPrecisionAndPast(){assertThrows(IllegalArgumentException.class,()->service.create(new AppointmentService.Create(patient.getId(),doctor.getId(),medical.getId(),at(9,0).withNano(1),null)));assertThrows(ManagementException.class,()->service.create(new AppointmentService.Create(patient.getId(),doctor.getId(),medical.getId(),LocalDateTime.of(2020,1,1,9,0),null)));}
}

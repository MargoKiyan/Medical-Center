package com.medicalcenter.management;

import com.medicalcenter.entity.*;
import com.medicalcenter.enums.UserRole;
import com.medicalcenter.repository.*;
import jakarta.persistence.EntityManager;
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
class DoctorScheduleServicePostgresTest {
    @DynamicPropertySource static void isolated(DynamicPropertyRegistry r) {String url=System.getenv("DB_URL");if(!"jdbc:postgresql://localhost:5432/medical_center_entity_test".equals(url))throw new IllegalStateException("Use isolated test database");r.add("spring.datasource.url",()->url);}
    @Autowired EntityManager em; @Autowired RoleRepository roles; @Autowired DoctorScheduleService service;
    Doctor doctor; LocalDate date=LocalDate.of(2030,1,7);
    @BeforeEach void setup() {
        var admin=new User("schedule_admin","hash",roles.findByName(UserRole.ADMIN).orElseThrow());var account=new User("schedule_doctor","hash",roles.findByName(UserRole.DOCTOR).orElseThrow());
        var specialty=new Specialty("Schedule test specialty");em.persist(admin);em.persist(account);em.persist(specialty);doctor=new Doctor(account,specialty,"Тест","Лікар",date);em.persist(doctor);em.flush();auth("schedule_admin",UserRole.ADMIN);
    }
    @AfterEach void clear(){SecurityContextHolder.clearContext();}
    void auth(String name,UserRole role){SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(name,null,List.of(new SimpleGrantedAuthority("ROLE_"+role.name()))));}
    DoctorScheduleService.Input input(int start,int end){return new DoctorScheduleService.Input(doctor.getId(),date,LocalTime.of(start,0),LocalTime.of(end,0));}
    @Test void systemTimezoneMatchesTestJvmSetting() { assertEquals(System.getProperty("user.timezone"), java.time.ZoneId.systemDefault().getId()); }
    @Test void savesAndReadsAdjacentIntervals() {service.create(input(9,10));service.create(input(10,11));em.clear();var rows=service.list(doctor.getId(),date,date);assertEquals(2,rows.size());assertEquals(LocalTime.of(9,0),rows.getFirst().startTime());}
    @Test void rejectsOverlapAndLeavesOriginal() {service.create(input(9,11));assertThrows(ManagementException.class,()->service.create(input(10,12)));assertEquals(1,service.list(doctor.getId(),date,date).size());}
    @Test void rejectsFullyContainedOverlap() {service.create(input(9,12));assertThrows(ManagementException.class,()->service.create(input(10,11)));}
    @Test void schedulesForDifferentDoctorsAreIndependent() {service.create(input(9,11));var u=new User("schedule_second_doctor","hash",roles.findByName(UserRole.DOCTOR).orElseThrow());em.persist(u);var second=new Doctor(u,doctor.getSpecialty(),"Другий","Лікар",date);em.persist(second);em.flush();service.create(new DoctorScheduleService.Input(second.getId(),date,LocalTime.of(9,0),LocalTime.of(11,0)));assertEquals(1,service.list(second.getId(),date,date).size());}
    @Test void movingScheduleToAnotherDoctorIsRejected() {var s=service.create(input(9,11));assertThrows(IllegalArgumentException.class,()->service.update(s.id(),new DoctorScheduleService.Input(doctor.getId()+100,date,LocalTime.of(9,0),LocalTime.of(11,0))));}
    @Test void permitsEditingOwnIntervalAndDeletingFreeInterval() {var s=service.create(input(9,11));service.update(s.id(),input(9,12));assertEquals(LocalTime.NOON,service.get(s.id()).endTime());service.delete(s.id());assertTrue(service.list(doctor.getId(),date,date).isEmpty());}
    @Test void rejectsInvalidOrderAndFractionalSeconds() {assertThrows(IllegalArgumentException.class,()->service.create(input(11,9)));assertThrows(jakarta.validation.ConstraintViolationException.class,()->service.create(new DoctorScheduleService.Input(doctor.getId(),date,LocalTime.of(9,0,0,1),LocalTime.NOON)));}
    @Test void existingAppointmentBlocksShrinkAndDelete() {
        var schedule=service.create(input(9,12));
        var medical=new MedicalService("Schedule service",new java.math.BigDecimal("10.00"),30);em.persist(medical);
        var link=new DoctorService(doctor,medical);em.persist(link);
        var patient=new Patient("SCHED-TST","Тест","Пацієнт",LocalDate.of(1990,1,1),"000");em.persist(patient);
        var admin=em.createQuery("select u from User u where u.username=:name",User.class).setParameter("name","schedule_admin").getSingleResult();
        var a=new Appointment(patient,link,admin,Instant.parse("2030-01-07T08:30:00Z"),Instant.parse("2030-01-07T09:00:00Z"),new java.math.BigDecimal("10.00"));em.persist(a);em.flush();
        assertThrows(ManagementException.class,()->service.update(schedule.id(),input(9,10)));
        assertThrows(ManagementException.class,()->service.delete(schedule.id()));
        assertEquals(LocalTime.NOON,service.get(schedule.id()).endTime());
    }
    private Appointment appointment(com.medicalcenter.enums.AppointmentStatus status) {
        var medical=new MedicalService("Schedule status service",new java.math.BigDecimal("10.00"),30);em.persist(medical);
        var link=new DoctorService(doctor,medical);em.persist(link);var patient=new Patient("SCHED-STATUS","Тест","Пацієнт",LocalDate.of(1990,1,1),"000");em.persist(patient);
        var admin=em.createQuery("select u from User u where u.username=:name",User.class).setParameter("name","schedule_admin").getSingleResult();
        var a=new Appointment(patient,link,admin,Instant.parse("2030-01-07T08:30:00Z"),Instant.parse("2030-01-07T09:00:00Z"),new java.math.BigDecimal("10.00"));a.setStatus(status);if(status==com.medicalcenter.enums.AppointmentStatus.CANCELLED)a.setCancellationReason("Тест");em.persist(a);em.flush();return a;
    }
    @Test void cancelledAppointmentDoesNotBlockDeletion() {var s=service.create(input(9,12));appointment(com.medicalcenter.enums.AppointmentStatus.CANCELLED);service.delete(s.id());assertTrue(service.list(doctor.getId(),date,date).isEmpty());}
    @Test void noShowDoesNotBlockDeletion() {var s=service.create(input(9,12));appointment(com.medicalcenter.enums.AppointmentStatus.NO_SHOW);service.delete(s.id());assertTrue(service.list(doctor.getId(),date,date).isEmpty());}
    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.EnumSource(value=com.medicalcenter.enums.AppointmentStatus.class,names={"SCHEDULED","ARRIVED","IN_PROGRESS","COMPLETED"})
    void protectedStatusesBlockDeletion(com.medicalcenter.enums.AppointmentStatus status) {var s=service.create(input(9,12));appointment(status);assertThrows(ManagementException.class,()->service.delete(s.id()));}
    @Test void adjacentIntervalsCannotBeCombinedToCoverAnAppointment() {var a=service.create(input(9,11));service.create(input(11,12));var visit=appointment(com.medicalcenter.enums.AppointmentStatus.SCHEDULED);visit.setEndAt(Instant.parse("2030-01-07T09:15:00Z"));em.flush();assertThrows(ManagementException.class,()->service.update(a.id(),input(9,11)));}
    @Test void completedAppointmentBlocksDeletion() {var s=service.create(input(9,12));appointment(com.medicalcenter.enums.AppointmentStatus.COMPLETED);assertThrows(ManagementException.class,()->service.delete(s.id()));}
    @Test void appointmentRemainsCoveredAfterExpandingInterval() {var s=service.create(input(9,12));appointment(com.medicalcenter.enums.AppointmentStatus.SCHEDULED);service.update(s.id(),input(8,13));assertEquals(LocalTime.of(8,0),service.get(s.id()).startTime());}
    @Test void rejectsLongOrInvertedPeriods() {assertThrows(IllegalArgumentException.class,()->service.list(null,date,date.plusDays(31)));assertThrows(IllegalArgumentException.class,()->service.list(null,date,date.minusDays(1)));}
    @Test void receptionistCanReadButCannotEdit() {var s=service.create(input(9,12));em.persist(new User("schedule_reception","hash",roles.findByName(UserRole.RECEPTIONIST).orElseThrow()));em.flush();auth("schedule_reception",UserRole.RECEPTIONIST);assertEquals(s.id(),service.get(s.id()).id());assertThrows(AccessDeniedException.class,()->service.delete(s.id()));}
    @Test void receptionistCanFindInactiveDoctorsInScheduleSelector() {doctor.setActive(false);em.persist(new User("schedule_reception","hash",roles.findByName(UserRole.RECEPTIONIST).orElseThrow()));em.flush();auth("schedule_reception",UserRole.RECEPTIONIST);assertEquals(doctor.getId(),service.doctors("Тест",0,20).getContent().getFirst().id());}
    @Test void inactiveDoctorCannotGetNewSchedule() {doctor.setActive(false);em.flush();assertThrows(ManagementException.class,()->service.create(input(9,12)));}
    @Test void doctorMayReadOnlyOwnAndCannotMutate() {var s=service.create(input(9,11));auth("schedule_doctor",UserRole.DOCTOR);assertEquals(s.id(),service.get(s.id()).id());assertThrows(AccessDeniedException.class,()->service.list(doctor.getId()+100,date,date));assertThrows(AccessDeniedException.class,()->service.delete(s.id()));}
}

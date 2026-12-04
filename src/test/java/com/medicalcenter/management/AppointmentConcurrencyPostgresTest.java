package com.medicalcenter.management;

import com.medicalcenter.entity.*;
import com.medicalcenter.enums.UserRole;
import com.medicalcenter.patient.PatientService;
import com.medicalcenter.repository.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.*;
import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.MOCK,properties={"spring.datasource.hikari.maximum-pool-size=4","spring.datasource.hikari.minimum-idle=0"})
@ActiveProfiles("postgres")
class AppointmentConcurrencyPostgresTest {
    @DynamicPropertySource static void isolated(DynamicPropertyRegistry r){String url=System.getenv("DB_URL");if(!"jdbc:postgresql://localhost:5432/medical_center_entity_test".equals(url))throw new IllegalStateException("Use isolated test database");r.add("spring.datasource.url",()->url);}
    @Autowired RoleRepository roles;@Autowired UserRepository users;@Autowired SpecialtyRepository specialties;@Autowired DoctorRepository doctors;@Autowired PatientRepository patients;@Autowired MedicalServiceRepository medical;@Autowired DoctorServiceRepository links;@Autowired DoctorScheduleRepository schedules;@Autowired AppointmentRepository appointments;@Autowired AppointmentService service;@Autowired DoctorScheduleService scheduleService;@Autowired PatientService patientService;@Autowired DoctorManagementService doctorManagement;@Autowired MedicalServiceManagementService serviceManagement;@Autowired DoctorServiceManagementService assignmentManagement;@Autowired TransactionTemplate tx;@Autowired JdbcTemplate jdbc;
    long doctor1,doctor2,patient1,patient2,med,schedule1,specialty,admin,account1,account2;LocalDate date=LocalDate.of(2032,1,5);
    @BeforeEach void setup(){tx.executeWithoutResult(st->{var a=users.save(new User("appointment_race_admin","hash",roles.findByName(UserRole.ADMIN).orElseThrow()));var u1=users.save(new User("appointment_race_doc1","hash",roles.findByName(UserRole.DOCTOR).orElseThrow()));var u2=users.save(new User("appointment_race_doc2","hash",roles.findByName(UserRole.DOCTOR).orElseThrow()));var sp=specialties.save(new Specialty("Appointment race specialty"));var d1=doctors.save(new Doctor(u1,sp,"Race","One",date));var d2=doctors.save(new Doctor(u2,sp,"Race","Two",date));var p1=patients.save(new Patient("RACE-ONE","Race","One",LocalDate.of(1990,1,1),"000"));var p2=patients.save(new Patient("RACE-TWO","Race","Two",LocalDate.of(1990,1,1),"001"));var m=medical.save(new MedicalService("Race service",new BigDecimal("40.00"),30));doctors.flush();patients.flush();medical.flush();links.save(new DoctorService(d1,m));links.save(new DoctorService(d2,m));var sched=schedules.saveAndFlush(new DoctorSchedule(d1,date,LocalTime.of(9,0),LocalTime.of(12,0)));schedules.save(new DoctorSchedule(d2,date,LocalTime.of(9,0),LocalTime.of(12,0)));doctor1=d1.getId();doctor2=d2.getId();patient1=p1.getId();patient2=p2.getId();med=m.getId();schedule1=sched.getId();specialty=sp.getId();admin=a.getId();account1=u1.getId();account2=u2.getId();});}
    @AfterEach void cleanup(){jdbc.update("delete from appointments where patient_id in (?,?)",patient1,patient2);jdbc.update("delete from doctor_schedules where doctor_id in (?,?)",doctor1,doctor2);jdbc.update("delete from doctor_services where doctor_id in (?,?)",doctor1,doctor2);jdbc.update("delete from doctors where id in (?,?)",doctor1,doctor2);jdbc.update("delete from patients where id in (?,?)",patient1,patient2);jdbc.update("delete from medical_services where id=?",med);jdbc.update("delete from specialties where id=?",specialty);jdbc.update("delete from users where id in (?,?,?)",admin,account1,account2);}
    interface Action {void run();}
    private boolean[] race(Action a,Action b) throws Exception {var pool=Executors.newFixedThreadPool(2);var ready=new CountDownLatch(2);var start=new CountDownLatch(1);try{var x=pool.submit(()->attempt(a,ready,start));var y=pool.submit(()->attempt(b,ready,start));assertTrue(ready.await(10,TimeUnit.SECONDS));start.countDown();return new boolean[]{x.get(25,TimeUnit.SECONDS),y.get(25,TimeUnit.SECONDS)};}finally{pool.shutdownNow();assertTrue(pool.awaitTermination(10,TimeUnit.SECONDS));}}
    private boolean attempt(Action action,CountDownLatch ready,CountDownLatch start) throws InterruptedException {SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated("appointment_race_admin",null,List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));try{ready.countDown();start.await();try{action.run();return true;}catch(ManagementException ex){return false;}}finally{SecurityContextHolder.clearContext();}}
    private void book(long patient,long doctor){service.create(new AppointmentService.Create(patient,doctor,med,date.atTime(10,0),null));}
    private int count(){return jdbc.queryForObject("select count(*) from appointments where patient_id in (?,?)",Integer.class,patient1,patient2);}
    @Test void exclusionViolationRollsBackWholeTransaction() {
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated("appointment_race_admin",null,List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));long id;try{id=service.create(new AppointmentService.Create(patient1,doctor1,med,date.atTime(10,0),null)).id();}finally{SecurityContextHolder.clearContext();}
        var ex=assertThrows(org.springframework.dao.DataIntegrityViolationException.class,()->tx.executeWithoutResult(st->{jdbc.update("update patients set phone='999' where id=?",patient2);jdbc.update("insert into appointments(patient_id,doctor_id,service_id,created_by,start_at,end_at,price_at_booking,status) select ?,doctor_id,service_id,created_by,start_at,end_at,price_at_booking,status from appointments where id=?",patient2,id);}));
        Throwable cause=ex;while(cause!=null && !(cause instanceof java.sql.SQLException))cause=cause.getCause();assertNotNull(cause);assertEquals("23P01",((java.sql.SQLException)cause).getSQLState());assertEquals("001",jdbc.queryForObject("select phone from patients where id=?",String.class,patient2));assertEquals(1,count());
    }
    @Test void simultaneousBookingsForOneDoctorProduceOneRow() throws Exception {var r=race(()->book(patient1,doctor1),()->book(patient2,doctor1));assertNotEquals(r[0],r[1]);assertEquals(1,count());}
    @Test void simultaneousBookingsForOnePatientAcrossDoctorsProduceOneRow() throws Exception {var r=race(()->book(patient1,doctor1),()->book(patient1,doctor2));assertNotEquals(r[0],r[1]);assertEquals(1,count());}
    @Test void bookingAndScheduleShrinkRemainConsistent() throws Exception {var r=race(()->book(patient1,doctor1),()->scheduleService.update(schedule1,new DoctorScheduleService.Input(doctor1,date,LocalTime.of(9,0),LocalTime.of(10,0))));assertNotEquals(r[0],r[1]);assertEquals(r[0]?1:0,count());assertEquals(r[0]?LocalTime.of(12,0):LocalTime.of(10,0),jdbc.queryForObject("select end_time from doctor_schedules where id=?",LocalTime.class,schedule1));}
    @Test void bookingAndPatientArchiveSerialize() throws Exception {var r=race(()->book(patient1,doctor1),()->patientService.archive(patient1));assertTrue(r[1]);assertEquals(r[0]?1:0,count());assertEquals(Boolean.FALSE,jdbc.queryForObject("select is_active from patients where id=?",Boolean.class,patient1));}
    @Test void bookingAndDoctorDeactivationSerialize() throws Exception {var r=race(()->book(patient1,doctor1),()->doctorManagement.setActive(doctor1,false));assertTrue(r[1]);assertEquals(r[0]?1:0,count());assertEquals(Boolean.FALSE,jdbc.queryForObject("select is_active from doctors where id=?",Boolean.class,doctor1));}
    @Test void bookingAndServiceDeactivationSerialize() throws Exception {var r=race(()->book(patient1,doctor1),()->serviceManagement.setActive(med,false));assertTrue(r[1]);assertEquals(r[0]?1:0,count());assertEquals(Boolean.FALSE,jdbc.queryForObject("select is_active from medical_services where id=?",Boolean.class,med));}
    @Test void bookingAndAssignmentDeactivationSerialize() throws Exception {var r=race(()->book(patient1,doctor1),()->assignmentManagement.setActive(doctor1,med,false));assertTrue(r[1]);assertEquals(r[0]?1:0,count());assertEquals(Boolean.FALSE,jdbc.queryForObject("select is_active from doctor_services where doctor_id=? and service_id=?",Boolean.class,doctor1,med));}
    @Test void concurrentArrivalAndCancellationCannotReopen() throws Exception {SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated("appointment_race_admin",null,List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));long id;try{id=service.create(new AppointmentService.Create(patient1,doctor1,med,date.atTime(10,0),null)).id();}finally{SecurityContextHolder.clearContext();}var r=race(()->service.arrive(id),()->service.cancel(id,new AppointmentService.Cancel("Тест")));assertTrue(r[1]);assertEquals("CANCELLED",jdbc.queryForObject("select status from appointments where id=?",String.class,id));assertEquals(1,count());}
}

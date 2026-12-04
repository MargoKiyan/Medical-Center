package com.medicalcenter.management;

import com.medicalcenter.entity.*;
import com.medicalcenter.enums.*;
import com.medicalcenter.repository.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.transaction.support.TransactionTemplate;

abstract class MedicalRecordFixture {
    static void isolated(DynamicPropertyRegistry r){String url=System.getenv("DB_URL");if(!"jdbc:postgresql://localhost:5432/medical_center_entity_test".equals(url))throw new IllegalStateException("Use isolated test database");r.add("spring.datasource.url",()->url);}
    @Autowired RoleRepository roles;@Autowired UserRepository users;@Autowired SpecialtyRepository specialties;@Autowired DoctorRepository doctors;@Autowired PatientRepository patients;@Autowired MedicalServiceRepository medical;@Autowired DoctorServiceRepository links;@Autowired AppointmentRepository appointments;@Autowired MedicalRecordRepository records;@Autowired MedicalRecordService service;@Autowired TransactionTemplate tx;@Autowired JdbcTemplate jdbc;
    long appointmentId,doctorId,patientId,serviceId,specialtyId,adminId,userId;
    @BeforeEach void fixture(){tx.executeWithoutResult(st->{var admin=users.save(new User("record_race_admin","hash",roles.findByName(UserRole.ADMIN).orElseThrow()));var u=users.save(new User("record_race_doctor","hash",roles.findByName(UserRole.DOCTOR).orElseThrow()));var sp=specialties.save(new Specialty("Record race specialty"));var d=doctors.save(new Doctor(u,sp,"Race","Doctor",LocalDate.of(2020,1,1)));var p=patients.save(new Patient("RECORD-RACE","Race","Patient",LocalDate.of(1990,1,1),"000"));var m=medical.save(new MedicalService("Record race service",new BigDecimal("40.00"),30));doctors.flush();patients.flush();medical.flush();var l=links.saveAndFlush(new DoctorService(d,m));var a=new Appointment(p,l,admin,Instant.parse("2032-01-05T07:00:00Z"),Instant.parse("2032-01-05T07:30:00Z"),new BigDecimal("40.00"));a.setStatus(AppointmentStatus.IN_PROGRESS);appointments.saveAndFlush(a);appointmentId=a.getId();doctorId=d.getId();patientId=p.getId();serviceId=m.getId();specialtyId=sp.getId();adminId=admin.getId();userId=u.getId();});}
    @AfterEach void cleanupFixture(){SecurityContextHolder.clearContext();jdbc.update("delete from medical_records where appointment_id=?",appointmentId);jdbc.update("delete from appointments where id=?",appointmentId);jdbc.update("delete from doctor_services where doctor_id=?",doctorId);jdbc.update("delete from doctors where id=?",doctorId);jdbc.update("delete from patients where id=?",patientId);jdbc.update("delete from medical_services where id=?",serviceId);jdbc.update("delete from specialties where id=?",specialtyId);jdbc.update("delete from users where id in (?,?)",adminId,userId);}
    void auth(){SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated("record_race_doctor",null,List.of(new SimpleGrantedAuthority("ROLE_DOCTOR"))));}
    MedicalRecordService.Complete input(){return new MedicalRecordService.Complete(null,null,"синтетичний огляд",null,null,null);}
    int recordCount(){return jdbc.queryForObject("select count(*) from medical_records where appointment_id=?",Integer.class,appointmentId);}
    String status(){return jdbc.queryForObject("select status from appointments where id=?",String.class,appointmentId);}
}

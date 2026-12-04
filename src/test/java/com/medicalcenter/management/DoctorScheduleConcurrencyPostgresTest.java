package com.medicalcenter.management;

import com.medicalcenter.entity.*;
import com.medicalcenter.enums.UserRole;
import com.medicalcenter.repository.*;
import java.time.*;
import java.util.List;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.*;
import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.MOCK,properties={"spring.datasource.hikari.maximum-pool-size=2","spring.datasource.hikari.minimum-idle=0"})
@ActiveProfiles("postgres")
class DoctorScheduleConcurrencyPostgresTest {
    @DynamicPropertySource static void isolated(DynamicPropertyRegistry r){String url=System.getenv("DB_URL");if(!"jdbc:postgresql://localhost:5432/medical_center_entity_test".equals(url))throw new IllegalStateException("Use isolated test database");r.add("spring.datasource.url",()->url);}
    @Autowired UserRepository users;@Autowired RoleRepository roles;@Autowired SpecialtyRepository specialties;@Autowired DoctorRepository doctors;@Autowired DoctorScheduleService schedules;@Autowired TransactionTemplate tx;@Autowired JdbcTemplate jdbc;
    @Test void simultaneousOverlappingCreatesAreSerialized() throws Exception {
        long[] ids=tx.execute(st->{var admin=users.save(new User("schedule_concurrent_admin","hash",roles.findByName(UserRole.ADMIN).orElseThrow()));var user=users.save(new User("schedule_concurrent_doc","hash",roles.findByName(UserRole.DOCTOR).orElseThrow()));var sp=specialties.save(new Specialty("Schedule concurrency specialty"));var doctor=doctors.saveAndFlush(new Doctor(user,sp,"Тест","Лікар",LocalDate.of(2020,1,1)));return new long[]{doctor.getId(),sp.getId(),user.getId(),admin.getId()};});
        var executor=Executors.newFixedThreadPool(2);var ready=new CountDownLatch(2);var start=new CountDownLatch(1);
        try {var a=executor.submit(()->attempt(ids[0],9,ready,start));var b=executor.submit(()->attempt(ids[0],10,ready,start));assertTrue(ready.await(10,TimeUnit.SECONDS));start.countDown();assertEquals(1,(a.get(20,TimeUnit.SECONDS)?1:0)+(b.get(20,TimeUnit.SECONDS)?1:0));assertEquals(1,jdbc.queryForObject("select count(*) from doctor_schedules where doctor_id=?",Integer.class,ids[0]));}
        finally {executor.shutdownNow();executor.awaitTermination(10,TimeUnit.SECONDS);jdbc.update("delete from doctor_schedules where doctor_id=?",ids[0]);jdbc.update("delete from doctors where id=?",ids[0]);jdbc.update("delete from specialties where id=?",ids[1]);jdbc.update("delete from users where id in (?,?)",ids[2],ids[3]);}
    }
    private boolean attempt(long doctorId,int hour,CountDownLatch ready,CountDownLatch start) throws InterruptedException {
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated("schedule_concurrent_admin",null,List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
        try {ready.countDown();start.await();try{schedules.create(new DoctorScheduleService.Input(doctorId,LocalDate.of(2030,1,7),LocalTime.of(hour,0),LocalTime.of(hour+2,0)));return true;}catch(ManagementException ex){return false;}}
        finally {SecurityContextHolder.clearContext();}
    }
}

package com.medicalcenter.management;

import com.medicalcenter.entity.*;
import com.medicalcenter.enums.UserRole;
import com.medicalcenter.repository.RoleRepository;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.*;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.MOCK,properties={"spring.datasource.hikari.maximum-pool-size=2","spring.datasource.hikari.minimum-idle=0"})
@ActiveProfiles("postgres") @Transactional
class DoctorScheduleApiPostgresTest {
    @DynamicPropertySource static void isolated(DynamicPropertyRegistry r){String url=System.getenv("DB_URL");if(!"jdbc:postgresql://localhost:5432/medical_center_entity_test".equals(url))throw new IllegalStateException("Use isolated test database");r.add("spring.datasource.url",()->url);}
    @Autowired EntityManager em;@Autowired RoleRepository roles;@Autowired WebApplicationContext context;MockMvc mvc;Doctor doctor;
    @BeforeEach void setup(){mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();for(var r:UserRole.values())em.persist(new User("schedule_api_"+r.name().toLowerCase(),"hash",roles.findByName(r).orElseThrow()));var account=new User("schedule_api_profile","hash",roles.findByName(UserRole.DOCTOR).orElseThrow());var sp=new Specialty("Schedule API specialty");em.persist(account);em.persist(sp);doctor=new Doctor(account,sp,"Тест","Лікар",LocalDate.of(2020,1,1));em.persist(doctor);em.flush();}
    String body(){return "{\"doctorId\":"+doctor.getId()+",\"workDate\":\"2030-01-07\",\"startTime\":\"09:00:00\",\"endTime\":\"10:00:00\"}";}
    @Test void adminCreatesAndReceptionistReads() throws Exception {mvc.perform(post("/api/schedules").with(user("schedule_api_admin").roles("ADMIN")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body())).andExpect(status().isCreated());mvc.perform(get("/api/schedules").with(user("schedule_api_receptionist").roles("RECEPTIONIST")).param("doctorId",doctor.getId().toString()).param("from","2030-01-07").param("to","2030-01-07")).andExpect(status().isOk()).andExpect(jsonPath("$[0].startTime").value("09:00:00"));}
    @Test void csrfProtectsAllWrites() throws Exception {var admin=user("schedule_api_admin").roles("ADMIN");mvc.perform(post("/api/schedules").with(admin).contentType(MediaType.APPLICATION_JSON).content(body())).andExpect(status().isForbidden());mvc.perform(put("/api/schedules/1").with(admin).contentType(MediaType.APPLICATION_JSON).content(body())).andExpect(status().isForbidden());mvc.perform(delete("/api/schedules/1").with(admin)).andExpect(status().isForbidden());}
    @Test void receptionistCannotModifyAndAnonymousCannotRead() throws Exception {mvc.perform(post("/api/schedules").with(user("schedule_api_receptionist").roles("RECEPTIONIST")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body())).andExpect(status().isForbidden());mvc.perform(get("/api/schedules").param("from","2030-01-07").param("to","2030-01-07")).andExpect(status().isUnauthorized());}
    @Test void doctorCannotAccessAnotherDoctorsSchedule() throws Exception {mvc.perform(get("/api/schedules").with(user("schedule_api_doctor").roles("DOCTOR")).param("doctorId",doctor.getId().toString()).param("from","2030-01-07").param("to","2030-01-07")).andExpect(status().isForbidden());}
}

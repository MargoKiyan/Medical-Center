package com.medicalcenter.management;

import com.medicalcenter.entity.*;
import com.medicalcenter.enums.UserRole;
import com.medicalcenter.repository.RoleRepository;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.*;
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
class AppointmentApiPostgresTest {
    @DynamicPropertySource static void isolated(DynamicPropertyRegistry r){String url=System.getenv("DB_URL");if(!"jdbc:postgresql://localhost:5432/medical_center_entity_test".equals(url))throw new IllegalStateException("Use isolated test database");r.add("spring.datasource.url",()->url);}
    @Autowired EntityManager em;@Autowired RoleRepository roles;@Autowired WebApplicationContext context;MockMvc mvc;Doctor doctor,other;Patient patient;MedicalService medical;
    @BeforeEach void setup(){mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();for(var r:UserRole.values())em.persist(new User("appointment_api_"+r.name().toLowerCase(),"hash",roles.findByName(r).orElseThrow()));var du=new User("appointment_api_profile","hash",roles.findByName(UserRole.DOCTOR).orElseThrow());var ou=new User("appointment_api_other","hash",roles.findByName(UserRole.DOCTOR).orElseThrow());var sp=new Specialty("Appointment API specialty");em.persist(du);em.persist(ou);em.persist(sp);doctor=new Doctor(du,sp,"Тест","Лікар",LocalDate.of(2020,1,1));other=new Doctor(ou,sp,"Другий","Лікар",LocalDate.of(2020,1,1));em.persist(doctor);em.persist(other);patient=new Patient("APPT-API","Тест","Пацієнт",LocalDate.of(1990,1,1),"000");em.persist(patient);medical=new MedicalService("Appointment API service",new BigDecimal("50.00"),30);em.persist(medical);em.flush();em.persist(new DoctorService(doctor,medical));em.persist(new DoctorSchedule(doctor,LocalDate.of(2032,1,5),LocalTime.of(9,0),LocalTime.of(17,0)));em.flush();}
    String body(){return "{\"patientId\":"+patient.getId()+",\"doctorId\":"+doctor.getId()+",\"serviceId\":"+medical.getId()+",\"start\":\"2032-01-05T09:00:00\",\"priceAtBooking\":0,\"status\":\"COMPLETED\"}";}
    @Test void createsAndIgnoresClientPriceAndStatus() throws Exception {mvc.perform(post("/api/appointments").with(user("appointment_api_receptionist").roles("RECEPTIONIST")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body())).andExpect(status().isCreated()).andExpect(jsonPath("$.priceAtBooking").value(50.00)).andExpect(jsonPath("$.status").value("SCHEDULED"));}
    @Test void conflictReturns409() throws Exception {var post=post("/api/appointments").with(user("appointment_api_admin").roles("ADMIN")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body());mvc.perform(post).andExpect(status().isCreated());mvc.perform(post).andExpect(status().isConflict());}
    @Test void missingCsrfIsForbiddenForWrites() throws Exception {var u=user("appointment_api_admin").roles("ADMIN");mvc.perform(post("/api/appointments").with(u).contentType(MediaType.APPLICATION_JSON).content(body())).andExpect(status().isForbidden());for(String action:new String[]{"reschedule","cancel","arrive","no-show","start"})mvc.perform(patch("/api/appointments/1/"+action).with(u).contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());}
    @Test void doctorCannotViewOtherDoctorOrWriteBooking() throws Exception {mvc.perform(get("/api/appointments").with(user("appointment_api_profile").roles("DOCTOR")).param("doctorId",other.getId().toString())).andExpect(status().isForbidden());mvc.perform(post("/api/appointments").with(user("appointment_api_profile").roles("DOCTOR")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body())).andExpect(status().isForbidden());}
    @Test void doctorMayFetchOwnButNotAnotherDoctorsAppointment() throws Exception {
        mvc.perform(post("/api/appointments").with(user("appointment_api_admin").roles("ADMIN")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body())).andExpect(status().isCreated());
        Long id=em.createQuery("select a.id from Appointment a where a.patient.id=:id",Long.class).setParameter("id",patient.getId()).getSingleResult();
        mvc.perform(get("/api/appointments/"+id).with(user("appointment_api_profile").roles("DOCTOR"))).andExpect(status().isOk());
        mvc.perform(get("/api/appointments/"+id).with(user("appointment_api_other").roles("DOCTOR"))).andExpect(status().isForbidden());
    }
    @Test void anonymousRequestIsUnauthorized() throws Exception {mvc.perform(get("/api/appointments")).andExpect(status().isUnauthorized());}
    @Test void excessivePageSizeRejected() throws Exception {mvc.perform(get("/api/appointments").with(user("appointment_api_admin").roles("ADMIN")).param("size","101")).andExpect(status().isBadRequest());}
}

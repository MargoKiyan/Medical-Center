package com.medicalcenter.management;

import com.medicalcenter.entity.*;
import com.medicalcenter.enums.*;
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
class MedicalRecordApiPostgresTest {
    @DynamicPropertySource static void isolated(DynamicPropertyRegistry r){String url=System.getenv("DB_URL");if(!"jdbc:postgresql://localhost:5432/medical_center_entity_test".equals(url))throw new IllegalStateException("Use isolated test database");r.add("spring.datasource.url",()->url);}
    @Autowired EntityManager em;@Autowired RoleRepository roles;@Autowired WebApplicationContext context;MockMvc mvc;Doctor doctor,other;Patient patient;Appointment appointment;
    @BeforeEach void setup(){mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();var admin=makeUser("record_api_admin",UserRole.ADMIN);makeUser("record_api_reception",UserRole.RECEPTIONIST);var u=makeUser("record_api_doctor",UserRole.DOCTOR);var u2=makeUser("record_api_other",UserRole.DOCTOR);var sp=new Specialty("Record API specialty");em.persist(sp);doctor=new Doctor(u,sp,"Тест","Лікар",LocalDate.of(2020,1,1));other=new Doctor(u2,sp,"Інший","Лікар",LocalDate.of(2020,1,1));em.persist(doctor);em.persist(other);patient=new Patient("RECORD-API","Тест","Пацієнт",LocalDate.of(1990,1,1),"000");em.persist(patient);var m=new MedicalService("Record API service",new BigDecimal("40.00"),30);em.persist(m);em.flush();var l=new DoctorService(doctor,m);em.persist(l);appointment=new Appointment(patient,l,admin,Instant.parse("2032-01-05T07:00:00Z"),Instant.parse("2032-01-05T07:30:00Z"),new BigDecimal("40.00"));appointment.setStatus(AppointmentStatus.IN_PROGRESS);em.persist(appointment);em.flush();}
    User makeUser(String name,UserRole role){var u=new User(name,"hash",roles.findByName(role).orElseThrow());em.persist(u);return u;}
    String path(){return "/api/appointments/"+appointment.getId();}
    String body(){return "{\"examinationResults\":\"синтетичний огляд\",\"diagnosis\":\"синтетичний діагноз\"}";}
    void finish() throws Exception {mvc.perform(post(path()+"/complete").with(user("record_api_doctor").roles("DOCTOR")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body())).andExpect(status().isOk());}
    @Test void doctorCompletesAndReadsRecord() throws Exception {finish();mvc.perform(get(path()+"/medical-record").with(user("record_api_doctor").roles("DOCTOR"))).andExpect(status().isOk()).andExpect(jsonPath("$.examinationResults").value("синтетичний огляд"));}
    @Test void invalidAndRepeatProduce400And409() throws Exception {mvc.perform(post(path()+"/complete").with(user("record_api_doctor").roles("DOCTOR")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"examinationResults\":\" \"}")).andExpect(status().isBadRequest());finish();mvc.perform(post(path()+"/complete").with(user("record_api_doctor").roles("DOCTOR")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body())).andExpect(status().isConflict());}
    @Test void clinicalDataDeniedToAdminReceptionAndOtherDoctor() throws Exception {finish();for(var role:new String[]{"ADMIN","RECEPTIONIST"})mvc.perform(get(path()+"/medical-record").with(user("record_api_"+(role.equals("ADMIN")?"admin":"reception")).roles(role))).andExpect(status().isForbidden());mvc.perform(get(path()+"/medical-record").with(user("record_api_other").roles("DOCTOR"))).andExpect(status().isNotFound());}
    @Test void clinicalEndpointDoesNotRevealOtherAppointmentExistence() throws Exception {mvc.perform(get(path()+"/medical-record").with(user("record_api_other").roles("DOCTOR"))).andExpect(status().isNotFound());mvc.perform(get("/api/appointments/999999999/medical-record").with(user("record_api_other").roles("DOCTOR"))).andExpect(status().isNotFound());}
    @Test void recordIdCannotBeUsedToReadAnotherDoctorsRecord() throws Exception {finish();Long id=em.createQuery("select m.id from MedicalRecord m where m.appointment.id = :appointmentId",Long.class).setParameter("appointmentId",appointment.getId()).getSingleResult();mvc.perform(get("/api/medical-records/"+id).with(user("record_api_doctor").roles("DOCTOR"))).andExpect(status().isOk());mvc.perform(get("/api/medical-records/"+id).with(user("record_api_other").roles("DOCTOR"))).andExpect(status().isNotFound());mvc.perform(get("/api/medical-records/"+id).with(user("record_api_admin").roles("ADMIN"))).andExpect(status().isForbidden());}
    @Test void csrfProtectsCompletionAndAnonymousIsUnauthorized() throws Exception {mvc.perform(post(path()+"/complete").with(user("record_api_doctor").roles("DOCTOR")).contentType(MediaType.APPLICATION_JSON).content(body())).andExpect(status().isForbidden());mvc.perform(get("/api/medical-records")).andExpect(status().isUnauthorized());}
    @Test void administrativeHistoryOmitsClinicalFields() throws Exception {finish();mvc.perform(get("/api/patients/"+patient.getId()+"/visit-history").with(user("record_api_reception").roles("RECEPTIONIST"))).andExpect(status().isOk()).andExpect(jsonPath("$.content[0].hasMedicalRecord").value(true)).andExpect(jsonPath("$.content[0].diagnosis").doesNotExist()).andExpect(jsonPath("$.content[0].examinationResults").doesNotExist()).andExpect(jsonPath("$.content[0].notes").doesNotExist());}
    @Test void doctorCannotViewAdministrativeHistory() throws Exception {mvc.perform(get("/api/patients/"+patient.getId()+"/visit-history").with(user("record_api_doctor").roles("DOCTOR"))).andExpect(status().isForbidden());}
}

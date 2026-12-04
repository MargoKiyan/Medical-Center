package com.medicalcenter.patient;

import com.medicalcenter.entity.Role;
import com.medicalcenter.entity.User;
import com.medicalcenter.enums.UserRole;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.MOCK, properties={"spring.datasource.hikari.maximum-pool-size=2", "spring.datasource.hikari.minimum-idle=0"})
@ActiveProfiles("postgres") @Transactional
class PatientApiPostgresTest {
    @DynamicPropertySource static void isolated(DynamicPropertyRegistry registry) {
        String url=System.getenv("DB_URL"); if(!"jdbc:postgresql://localhost:5432/medical_center_entity_test".equals(url)) throw new IllegalStateException("Use isolated test database");
        registry.add("spring.datasource.url",()->url);
    }
    @Autowired EntityManager em;
    @Autowired WebApplicationContext context;
    MockMvc mvc;
    final String body="""
      {"cardNumber":"API-CARD","lastName":"Тестенко","firstName":"Олена","birthDate":"1990-01-01","phone":"000"}
      """;
    @BeforeEach void setup() {
        mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        for (UserRole role: UserRole.values()) {
            Role r=em.createQuery("select r from Role r where r.name=:name",Role.class).setParameter("name",role).getSingleResult();
            em.persist(new User("patient_api_"+role.name().toLowerCase(java.util.Locale.ROOT),"hash",r));
        }
        em.flush();
    }
    @Test void anonymousApiReturns401NotLoginHtml() throws Exception { mvc.perform(get("/api/patients")).andExpect(status().isUnauthorized()); }
    @Test void doctorCannotAccessRegistry() throws Exception { mvc.perform(get("/api/patients").with(user("patient_api_doctor").roles("DOCTOR"))).andExpect(status().isForbidden()); }
    @Test void adminCreatesAndSearches() throws Exception {
        mvc.perform(post("/api/patients").with(user("patient_api_admin").roles("ADMIN")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.cardNumber").value("API-CARD"));
        em.clear();
        mvc.perform(get("/api/patients").with(user("patient_api_admin").roles("ADMIN")).param("lastName","тест"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
    }
    @Test void receptionistCanReadAndInvalidPageReturns400() throws Exception {
        mvc.perform(get("/api/patients").with(user("patient_api_receptionist").roles("RECEPTIONIST"))).andExpect(status().isOk());
        mvc.perform(get("/api/patients").with(user("patient_api_receptionist").roles("RECEPTIONIST")).param("size","101")).andExpect(status().isBadRequest());
    }
    @Test void updatesArchivesAndRestoresOverHttp() throws Exception {
        mvc.perform(post("/api/patients").with(user("patient_api_admin").roles("ADMIN")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isCreated());
        Long id=em.createQuery("select p.id from Patient p where p.cardNumber=:card",Long.class).setParameter("card","API-CARD").getSingleResult();
        mvc.perform(put("/api/patients/"+id).with(user("patient_api_admin").roles("ADMIN")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body.replace("000", "111")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.phone").value("111"));
        mvc.perform(patch("/api/patients/"+id+"/archive").with(user("patient_api_admin").roles("ADMIN")).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));
        mvc.perform(patch("/api/patients/"+id+"/restore").with(user("patient_api_admin").roles("ADMIN")).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.active").value(true));
        mvc.perform(get("/api/patients/"+id).with(user("patient_api_admin").roles("ADMIN"))).andExpect(status().isOk());
    }
    @Test void duplicateCardReturnsConflict() throws Exception {
        mvc.perform(post("/api/patients").with(user("patient_api_admin").roles("ADMIN")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isCreated());
        mvc.perform(post("/api/patients").with(user("patient_api_admin").roles("ADMIN")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isConflict());
    }
    @Test void malformedAndInvalidCsrfAreRejected() throws Exception {
        mvc.perform(post("/api/patients").with(user("patient_api_admin").roles("ADMIN")).with(csrf().useInvalidToken()).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isForbidden());
        mvc.perform(post("/api/patients").with(user("patient_api_admin").roles("ADMIN")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body.replace("1990-01-01", "2999-01-01"))).andExpect(status().isBadRequest());
    }
    @Test void postPutAndPatchWithoutCsrfAreForbidden() throws Exception {
        mvc.perform(post("/api/patients").with(user("patient_api_admin").roles("ADMIN")).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isForbidden());
        mvc.perform(put("/api/patients/1").with(user("patient_api_admin").roles("ADMIN")).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isForbidden());
        mvc.perform(patch("/api/patients/1/archive").with(user("patient_api_admin").roles("ADMIN"))).andExpect(status().isForbidden());
    }
    @Test void missingPatientIs404AndInvalidBodyIs400() throws Exception {
        mvc.perform(get("/api/patients/999999999").with(user("patient_api_admin").roles("ADMIN"))).andExpect(status().isNotFound());
        mvc.perform(post("/api/patients").with(user("patient_api_admin").roles("ADMIN")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }
}

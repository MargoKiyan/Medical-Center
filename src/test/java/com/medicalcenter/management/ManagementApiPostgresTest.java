package com.medicalcenter.management;

import com.medicalcenter.entity.User;
import com.medicalcenter.enums.UserRole;
import com.medicalcenter.repository.RoleRepository;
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

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.MOCK,properties={"spring.datasource.hikari.maximum-pool-size=2","spring.datasource.hikari.minimum-idle=0"})
@ActiveProfiles("postgres") @Transactional
class ManagementApiPostgresTest {
    @DynamicPropertySource static void isolated(DynamicPropertyRegistry registry){String url=System.getenv("DB_URL");if(!"jdbc:postgresql://localhost:5432/medical_center_entity_test".equals(url))throw new IllegalStateException("Use isolated test database");registry.add("spring.datasource.url",()->url);}
    @Autowired EntityManager em;@Autowired RoleRepository roles;@Autowired WebApplicationContext context;MockMvc mvc;
    @BeforeEach void setup(){mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();for(var r:UserRole.values())em.persist(new User("management_api_"+r.name().toLowerCase(),"hash",roles.findByName(r).orElseThrow()));em.flush();}
    @Test void adminCreatesUserWithoutExposingPasswordHash() throws Exception {
        mvc.perform(post("/api/users").with(user("management_api_admin").roles("ADMIN")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"api_new_doc\",\"password\":\"synthetic-password-123\",\"role\":\"DOCTOR\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.username").value("api_new_doc")).andExpect(jsonPath("$.passwordHash").doesNotExist());
    }
    @Test void receptionistCanReadButNotModifyCatalog() throws Exception {
        mvc.perform(get("/api/specialties").with(user("management_api_receptionist").roles("RECEPTIONIST"))).andExpect(status().isOk());
        mvc.perform(post("/api/specialties").with(user("management_api_receptionist").roles("RECEPTIONIST")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"X\"}"))
                .andExpect(status().isForbidden());
    }
    @Test void anonymousAndDoctorCannotAccessAdminResource() throws Exception {
        mvc.perform(get("/api/users")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/users").with(user("management_api_doctor").roles("DOCTOR"))).andExpect(status().isForbidden());
    }
    @Test void csrfProtectsWrites() throws Exception {
        mvc.perform(post("/api/services").with(user("management_api_admin").roles("ADMIN")).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }
    @Test void pricePrecisionAndPageBoundsAreValidated() throws Exception {
        mvc.perform(post("/api/services").with(user("management_api_admin").roles("ADMIN")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Price\",\"price\":1.234,\"durationMinutes\":20}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/doctors").with(user("management_api_admin").roles("ADMIN")).param("size","101")).andExpect(status().isBadRequest());
    }
}

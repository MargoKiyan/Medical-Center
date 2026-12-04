package com.medicalcenter.management;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.*;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.MOCK,properties={"spring.datasource.hikari.maximum-pool-size=2","spring.datasource.hikari.minimum-idle=0"})
@ActiveProfiles("postgres")
class StatisticsApiPostgresTest extends MedicalRecordFixture {
    @DynamicPropertySource static void database(DynamicPropertyRegistry r){isolated(r);}
    @Autowired WebApplicationContext context; MockMvc mvc;
    @BeforeEach void setupMvc(){mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();}
    @Test void adminReadsSummaryWithoutConfidentialFields() throws Exception {mvc.perform(get("/api/statistics/summary?from=2032-01-05&to=2032-01-05").with(user("record_race_admin").roles("ADMIN"))).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk()).andExpect(jsonPath("$.appointments").value(1)).andExpect(jsonPath("$.passwordHash").doesNotExist()).andExpect(jsonPath("$.diagnosis").doesNotExist());}
    @Test void doctorAndAnonymousAreDenied() throws Exception {mvc.perform(get("/api/statistics/summary?from=2032-01-05&to=2032-01-05").with(user("record_race_doctor").roles("DOCTOR"))).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());mvc.perform(get("/api/statistics/summary?from=2032-01-05&to=2032-01-05")).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isUnauthorized());}
    @Test void invalidPeriodIsBadRequest() throws Exception {mvc.perform(get("/api/statistics/summary?from=2030-01-01&to=2032-01-01").with(user("record_race_admin").roles("ADMIN"))).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isBadRequest());}
    @Test void allReportingEndpointsAreAvailableToAdmin() throws Exception {for(String path:new String[]{"appointment-statuses?from=2032-01-05&to=2032-01-05","doctors?from=2032-01-05&to=2032-01-05","services?from=2032-01-05&to=2032-01-05","completed-value?from=2032-01-05&to=2032-01-05","monthly?from=2032-01-05&to=2032-01-05","patients-without-completed-visits"})mvc.perform(get("/api/statistics/"+path).with(user("record_race_admin").roles("ADMIN"))).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk());}
}

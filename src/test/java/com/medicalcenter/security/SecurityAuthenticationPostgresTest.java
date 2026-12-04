package com.medicalcenter.security;

import com.medicalcenter.entity.User;
import com.medicalcenter.enums.UserRole;
import com.medicalcenter.repository.RoleRepository;
import jakarta.persistence.EntityManager;
import java.util.Locale;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("postgres")
@Transactional
class SecurityAuthenticationPostgresTest {
    @DynamicPropertySource static void isolatedDatabase(DynamicPropertyRegistry registry) {
        String url = System.getenv("DB_URL");
        if (!"jdbc:postgresql://localhost:5432/medical_center_entity_test".equals(url))
            throw new IllegalStateException("Use the isolated medical_center_entity_test database");
        registry.add("spring.datasource.url", () -> url);
    }
    @Autowired WebApplicationContext context;
    @Autowired EntityManager em;
    @Autowired RoleRepository roles;
    @Autowired PasswordEncoder encoder;
    @Autowired com.medicalcenter.service.CabinetService cabinets;
    @Autowired com.medicalcenter.repository.UserRepository users;
    @Autowired CurrentUserService currentUsers;
    @Autowired com.medicalcenter.management.UserManagementService userManagement;
    @Autowired com.medicalcenter.repository.SpecialtyRepository specialties;
    @Autowired FilterChainProxy springSecurityFilterChain;
    private MockMvc mvc;
    private static final String PASSWORD = "synthetic test password";

    @BeforeEach void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        String hash = encoder.encode(PASSWORD);
        for (UserRole role : UserRole.values())
            em.persist(new User("http_" + role.name().toLowerCase(Locale.ROOT), hash, roles.findByName(role).orElseThrow()));
        var inactive = new User("http_inactive", hash, roles.findByName(UserRole.DOCTOR).orElseThrow());
        inactive.setActive(false); em.persist(inactive);
        em.flush(); em.clear();
    }
    private MvcResult login(String username, String password, MockHttpSession session) throws Exception {
        return mvc.perform(post("/login").session(session).with(request -> { request.setRequestedSessionId(session.getId()); request.setRequestedSessionIdValid(true); return request; }).with(csrf()).param("username", username).param("password", password)).andReturn();
    }
    private MockHttpSession authenticatedSession() throws Exception {
        var result = login("http_admin", PASSWORD, new MockHttpSession());
        assertEquals(302, result.getResponse().getStatus());
        assertFalse(result.getResponse().getRedirectedUrl().contains("error"));
        return (MockHttpSession) result.getRequest().getSession(false);
    }
    private SecurityContext securityContext(MockHttpSession session) {
        return (SecurityContext) session.getAttribute("SPRING_SECURITY_CONTEXT");
    }
    @ParameterizedTest @EnumSource(UserRole.class)
    void authenticatesEachRole(UserRole role) throws Exception {
        var result = login("http_" + role.name().toLowerCase(Locale.ROOT), PASSWORD, new MockHttpSession());
        var auth = securityContext((MockHttpSession)result.getRequest().getSession(false)).getAuthentication();
        assertTrue(auth.isAuthenticated());
        assertTrue(auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_" + role.name())));
    }
    @Test void authenticatesNormalizedLogin() throws Exception {
        var result = login(" HTTP_ADMIN ", PASSWORD, new MockHttpSession());
        assertEquals("http_admin", securityContext((MockHttpSession)result.getRequest().getSession(false)).getAuthentication().getName());
    }
    @Test void wrongPasswordReturnsGeneralFailure() throws Exception { assertFailure("http_admin", "incorrect"); }
    @Test void missingUserReturnsGeneralFailure() throws Exception { assertFailure("http_absent", PASSWORD); }
    @Test void inactiveUserReturnsGeneralFailure() throws Exception { assertFailure("http_inactive", PASSWORD); }
    @Test void invalidUsernameReturnsGeneralFailure() throws Exception { assertFailure("  ", PASSWORD); }
    private void assertFailure(String username, String password) throws Exception {
        var result = login(username, password, new MockHttpSession());
        assertEquals(302, result.getResponse().getStatus());
        assertTrue(result.getResponse().getRedirectedUrl().endsWith("/login?error"));
        assertTrue(result.getResponse().getContentAsString().isEmpty());
        var session = (MockHttpSession)result.getRequest().getSession(false);
        assertTrue(session == null || securityContext(session) == null);
    }
    @Test void failureResponsesAreIndistinguishable() throws Exception {
        var wrong = login("http_admin", "wrong", new MockHttpSession()).getResponse();
        var missing = login("http_absent", PASSWORD, new MockHttpSession()).getResponse();
        var inactive = login("http_inactive", PASSWORD, new MockHttpSession()).getResponse();
        assertEquals(wrong.getStatus(), missing.getStatus()); assertEquals(wrong.getStatus(), inactive.getStatus());
        assertEquals(wrong.getRedirectedUrl(), missing.getRedirectedUrl()); assertEquals(wrong.getRedirectedUrl(), inactive.getRedirectedUrl());
        assertEquals(wrong.getContentAsString(), missing.getContentAsString()); assertEquals(wrong.getContentAsString(), inactive.getContentAsString());
    }
    @Test void maintainsAuthenticationAcrossRequests() throws Exception {
        MockHttpSession session = authenticatedSession();
        mvc.perform(get("/api/private").session(session));
        assertEquals("http_admin", securityContext(session).getAuthentication().getName());
    }
    @Test void changesSessionIdOnLogin() throws Exception {
        var session = new MockHttpSession(); session.setNew(false); String previous = session.getId();
        var result = login("http_admin", PASSWORD, session);
        assertNotEquals(previous, result.getRequest().getSession(false).getId());
    }
    @Test void erasesCredentialsAndDoesNotStoreEntityOrHashInPrincipal() throws Exception {
        var authentication = securityContext(authenticatedSession()).getAuthentication();
        assertNull(authentication.getCredentials());
        assertInstanceOf(UserDetails.class, authentication.getPrincipal());
        assertNull(((UserDetails) authentication.getPrincipal()).getPassword());
        assertFalse(authentication.getPrincipal() instanceof User);
    }
    @Test void logoutInvalidatesSessionAndClearsAuthentication() throws Exception {
        var session = authenticatedSession();
        mvc.perform(post("/logout").session(session).with(csrf())).andExpect(status().is3xxRedirection());
        assertTrue(session.isInvalid());
    }
    @Test void oldSessionCannotAccessProtectedResourceAfterLogout() throws Exception {
        var session = authenticatedSession();
        String oldId = session.getId();
        mvc.perform(post("/logout").session(session).with(csrf())).andExpect(status().is3xxRedirection());
        var stale = new MockHttpSession(context.getServletContext(), oldId);
        mvc.perform(get("/api/private").session(stale)).andExpect(status().isUnauthorized());
    }
    @Test void internalVaadinHeartbeatPassesSpringSecurityFilters() throws Exception {
        var session = authenticatedSession();
        var request = new MockHttpServletRequest(context.getServletContext(), "POST", "/");
        request.setServletPath("/");
        request.setParameter("v-r", "heartbeat");
        request.setSession(session);
        var response = new MockHttpServletResponse();
        var reachedApplication = new java.util.concurrent.atomic.AtomicBoolean();
        springSecurityFilterChain.doFilter(request, response, (req, res) -> reachedApplication.set(true));
        assertTrue(reachedApplication.get(), "Vaadin internal request must reach the framework");
    }
    @Test void loginWithCorrectCredentialsButNoCsrfIsForbidden() throws Exception {
        var result = mvc.perform(post("/login").param("username", "http_admin").param("password", PASSWORD))
                .andExpect(status().isForbidden()).andReturn();
        var session = (MockHttpSession) result.getRequest().getSession(false);
        assertTrue(session == null || securityContext(session) == null);
    }
    @Test void loginWithInvalidCsrfIsForbidden() throws Exception {
        var result = mvc.perform(post("/login").with(csrf().useInvalidToken())
                .param("username", "http_admin").param("password", PASSWORD))
                .andExpect(status().isForbidden()).andReturn();
        var session = (MockHttpSession) result.getRequest().getSession(false);
        assertTrue(session == null || securityContext(session) == null);
    }
    @Test void loginWithAnotherSessionsCsrfIsForbidden() throws Exception {
        var repository = new org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository();
        var first = new MockHttpServletRequest(); first.setSession(new MockHttpSession());
        var response = new MockHttpServletResponse();
        var token = repository.generateToken(first); repository.saveToken(token, first, response);
        var handler = new org.springframework.security.web.csrf.XorCsrfTokenRequestAttributeHandler();
        handler.handle(first, response, () -> token);
        var masked = (org.springframework.security.web.csrf.CsrfToken) first.getAttribute(org.springframework.security.web.csrf.CsrfToken.class.getName());
        var second = new MockHttpSession();
        var result = mvc.perform(post("/login").session(second).param(masked.getParameterName(), masked.getToken())
                .param("username", "http_admin").param("password", PASSWORD))
                .andExpect(status().isForbidden()).andReturn();
        assertNull(securityContext((MockHttpSession) result.getRequest().getSession(false)));
    }
    @ParameterizedTest @org.junit.jupiter.params.provider.ValueSource(strings = {"uidl", "heartbeat", "init"})
    void frameworkParametersCannotBypassLoginCsrf(String type) throws Exception {
        var result = mvc.perform(post("/login").param("v-r", type).param("username", "http_admin").param("password", PASSWORD))
                .andExpect(status().isForbidden()).andReturn();
        var session = (MockHttpSession) result.getRequest().getSession(false);
        assertTrue(session == null || securityContext(session) == null);
    }
    @ParameterizedTest @org.junit.jupiter.params.provider.ValueSource(strings = {"uidl", "heartbeat", "init"})
    void frameworkParametersCannotBypassApiCsrf(String type) throws Exception {
        mvc.perform(post("/api/private").param("v-r", type).param("username", "http_admin").param("password", PASSWORD)).andExpect(status().isForbidden());
    }
    @Test void adminCannotCallDoctorOrReceptionistCabinetMethods() {
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(
                org.springframework.security.authentication.UsernamePasswordAuthenticationToken.authenticated("http_admin", null,
                        java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_ADMIN"))));
        try {
            assertFalse(cabinets.administratorModules().isEmpty());
            assertThrows(org.springframework.security.access.AccessDeniedException.class, cabinets::doctorModules);
            assertThrows(org.springframework.security.access.AccessDeniedException.class, cabinets::receptionistModules);
        } finally { org.springframework.security.core.context.SecurityContextHolder.clearContext(); }
    }
    @Test void receptionistCannotCallDoctorCabinetMethod() {
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(
                org.springframework.security.authentication.UsernamePasswordAuthenticationToken.authenticated("http_receptionist", null,
                        java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_RECEPTIONIST"))));
        try { assertFalse(cabinets.receptionistModules().isEmpty());
            assertThrows(org.springframework.security.access.AccessDeniedException.class, cabinets::doctorModules);
        } finally { org.springframework.security.core.context.SecurityContextHolder.clearContext(); }
    }
    @Test void currentUserIncludesDoctorProfileWithoutPassword() {
        var user = users.findByUsername("http_doctor").orElseThrow();
        var doctor = new com.medicalcenter.entity.Doctor(user, specialties.findAll().getFirst(), "Синтетичний", "Лікар", java.time.LocalDate.of(2024, 1, 1));
        em.persist(doctor); em.flush(); em.clear();
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(
                org.springframework.security.authentication.UsernamePasswordAuthenticationToken.authenticated("http_doctor", null,
                        java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_DOCTOR"))));
        try {
            var current = currentUsers.requireCurrent();
            assertEquals(user.getId(), current.id()); assertEquals("http_doctor", current.username());
            assertEquals(UserRole.DOCTOR, current.role()); assertEquals(doctor.getId(), current.doctorId()); assertTrue(current.active());
            assertFalse(cabinets.doctorModules().isEmpty());
        } finally { org.springframework.security.core.context.SecurityContextHolder.clearContext(); }
    }
    @Test void deactivatedUserCannotCallProtectedMethodEvenWithExistingAuthentication() {
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(
                org.springframework.security.authentication.UsernamePasswordAuthenticationToken.authenticated("http_admin", null,
                        java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_ADMIN"))));
        try {
            var user = users.findByUsername("http_admin").orElseThrow(); user.setActive(false); em.flush(); em.clear();
            assertThrows(org.springframework.security.access.AccessDeniedException.class, cabinets::administratorModules);
        } finally { org.springframework.security.core.context.SecurityContextHolder.clearContext(); }
    }
    @Test void deactivatedUserSessionIsInvalidated() throws Exception {
        var session = authenticatedSession();
        var user = users.findByUsername("http_admin").orElseThrow(); user.setActive(false); em.flush(); em.clear();
        mvc.perform(get("/api/private").session(session)).andExpect(status().isUnauthorized());
        assertTrue(session.isInvalid());
    }
    @Test void changingRoleThroughManagementInvalidatesOldSession() throws Exception {
        var adminSession=authenticatedSession();
        var doctorLogin=login("http_doctor",PASSWORD,new MockHttpSession());
        var doctorSession=(MockHttpSession) doctorLogin.getRequest().getSession(false);
        var doctorId=users.findByUsername("http_doctor").orElseThrow().getId();
        org.springframework.security.core.context.SecurityContextHolder.setContext(securityContext(adminSession));
        try { userManagement.changeRole(doctorId,UserRole.RECEPTIONIST); }
        finally { org.springframework.security.core.context.SecurityContextHolder.clearContext(); }
        mvc.perform(get("/api/private").session(doctorSession)).andExpect(status().isUnauthorized());
        assertTrue(doctorSession.isInvalid());
    }
    @Test void changedRoleInvalidatesPreviousSessionAndMethodAuthority() throws Exception {
        var session = authenticatedSession();
        var user = users.findByUsername("http_admin").orElseThrow(); user.setRole(roles.findByName(UserRole.DOCTOR).orElseThrow()); em.flush(); em.clear();
        mvc.perform(get("/api/private").session(session)).andExpect(status().isUnauthorized());
        assertTrue(session.isInvalid());
    }
    @Test void rejectsPostWithoutCsrf() throws Exception { mvc.perform(post("/api/private")).andExpect(status().isForbidden()); }
    @Test void rejectsFutureApiForAnonymousUser() throws Exception { mvc.perform(get("/api/private")).andExpect(status().isUnauthorized()); }
}

package com.medicalcenter.security;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.UUID;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("postgres")
class SecurityVaadinHttpPostgresTest {
    @DynamicPropertySource static void isolatedDatabase(DynamicPropertyRegistry registry) {
        String url = System.getenv("DB_URL");
        if (!"jdbc:postgresql://localhost:5432/medical_center_entity_test".equals(url))
            throw new IllegalStateException("Use the isolated medical_center_entity_test database");
        registry.add("spring.datasource.url", () -> url);
    }
    @LocalServerPort int port;
    @Autowired Environment environment;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder encoder;
    private final HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).build();
    private HttpResponse<String> get(String path) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }
    @Test void loginRouteIsReachableAnonymously() throws Exception {
        var response = get("/login");
        assertEquals(200, response.statusCode());
    }
    @Test void homeDoesNotExposeContentToAnonymousUser() throws Exception {
        var response = get("/");
        assertEquals(302, response.statusCode());
        assertTrue(response.headers().firstValue("location").orElseThrow().contains("/login"));
    }
    @Test void sessionPolicyAndCookiePropertiesAreConfigured() {
        assertEquals("30m", environment.getProperty("server.servlet.session.timeout"));
        assertEquals("true", environment.getProperty("server.servlet.session.cookie.http-only"));
        assertEquals("lax", environment.getProperty("server.servlet.session.cookie.same-site"));
        assertNull(environment.getProperty("server.servlet.session.cookie.secure"));
    }
    @Test void realHttpLoginChangesSessionAndSetsCookieAttributes() throws Exception {
        String username = "http_live_" + UUID.randomUUID().toString().replace("-", "");
        String password = "synthetic live password";
        jdbc.update("insert into users(username, password_hash, role_id) select ?, ?, id from roles where name = 'ADMIN'", username, encoder.encode(password));
        try {
            var initial = get("/");
            String initialCookie = initial.headers().allValues("set-cookie").stream().filter(c -> c.startsWith("JSESSIONID=")).findFirst().orElseThrow();
            assertTrue(initialCookie.toLowerCase(java.util.Locale.ROOT).contains("httponly"));
            assertTrue(initialCookie.toLowerCase(java.util.Locale.ROOT).contains("samesite=lax"));
            assertFalse(initialCookie.toLowerCase(java.util.Locale.ROOT).contains("; secure"));
            String oldId = initialCookie.split(";", 2)[0];
            var loginPage = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/login"))
                    .header("Cookie", oldId).GET().build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(200, loginPage.statusCode());
            assertTrue(loginPage.headers().firstValue("cache-control").orElse("").contains("no-store"));
            var document = org.jsoup.Jsoup.parse(loginPage.body());
            var parameter = document.selectFirst("meta[name=_csrf_parameter]");
            var token = document.selectFirst("meta[name=_csrf]");
            assertNotNull(parameter); assertNotNull(token);
            String body = "username=" + username + "&password=" + java.net.URLEncoder.encode(password, java.nio.charset.StandardCharsets.UTF_8)
                    + "&" + java.net.URLEncoder.encode(parameter.attr("content"), java.nio.charset.StandardCharsets.UTF_8)
                    + "=" + java.net.URLEncoder.encode(token.attr("content"), java.nio.charset.StandardCharsets.UTF_8);
            var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/login"))
                    .header("Content-Type", "application/x-www-form-urlencoded").header("Cookie", oldId)
                    .POST(HttpRequest.BodyPublishers.ofString(body)).build();
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            assertEquals(302, response.statusCode());
            assertFalse(response.headers().firstValue("location").orElseThrow().contains("error"));
            String newCookie = response.headers().allValues("set-cookie").stream().filter(c -> c.startsWith("JSESSIONID=")).findFirst().orElseThrow();
            String newId = newCookie.split(";", 2)[0];
            assertNotEquals(oldId, newId);
            var authorized = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/")).header("Cookie", newId).GET().build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(200, authorized.statusCode());
            var stale = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/")).header("Cookie", oldId).GET().build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(302, stale.statusCode());
        } finally {
            jdbc.update("delete from users where username = ?", username);
        }
    }

}

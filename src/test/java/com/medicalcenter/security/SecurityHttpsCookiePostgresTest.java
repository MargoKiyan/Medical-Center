package com.medicalcenter.security;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.util.Locale;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("postgres")
class SecurityHttpsCookiePostgresTest {
    private static Path directory;
    @DynamicPropertySource static void isolatedDatabaseAndTls(DynamicPropertyRegistry registry) {
        String url = System.getenv("DB_URL");
        if (!"jdbc:postgresql://localhost:5432/medical_center_entity_test".equals(url))
            throw new IllegalStateException("Use the isolated medical_center_entity_test database");
        try {
            directory = Files.createTempDirectory("medical-test-tls-");
            Path store = directory.resolve("localhost.p12");
            Process keytool = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "keytool").toString(),
                    "-genkeypair", "-alias", "localhost", "-keyalg", "RSA", "-validity", "1",
                    "-dname", "CN=localhost", "-ext", "SAN=dns:localhost", "-storetype", "PKCS12",
                    "-keystore", store.toString(), "-storepass", "testonly", "-keypass", "testonly", "-noprompt")
                    .redirectErrorStream(true).start();
            keytool.getInputStream().transferTo(java.io.OutputStream.nullOutputStream());
            if (keytool.waitFor() != 0) throw new IllegalStateException("Could not create temporary TLS key");
            registry.add("spring.datasource.url", () -> url);
            registry.add("server.ssl.enabled", () -> "true");
            registry.add("server.ssl.key-store", () -> store.toString());
            registry.add("server.ssl.key-store-password", () -> "testonly");
            registry.add("server.ssl.key-store-type", () -> "PKCS12");
        } catch (Exception ex) { throw new IllegalStateException("Could not prepare HTTPS test", ex); }
    }
    @AfterAll static void removeTemporaryKey() throws Exception {
        if (directory != null) { Files.deleteIfExists(directory.resolve("localhost.p12")); Files.deleteIfExists(directory); }
    }
    @LocalServerPort int port;
    @Test void httpsSessionCookieIsSecureHttpOnlyAndSameSiteLax() throws Exception {
        TrustManager[] trustTestCertificate = {new X509TrustManager() {
            public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
            public void checkClientTrusted(X509Certificate[] chain, String authType) { }
            public void checkServerTrusted(X509Certificate[] chain, String authType) { }
        }};
        SSLContext ssl = SSLContext.getInstance("TLS");
        ssl.init(null, trustTestCertificate, new SecureRandom());
        var client = HttpClient.newBuilder().sslContext(ssl).followRedirects(HttpClient.Redirect.NEVER).build();
        var request = HttpRequest.newBuilder(URI.create("https://localhost:" + port + "/")).GET().build();
        var response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(302, response.statusCode());
        String cookie = response.headers().allValues("set-cookie").stream().filter(c -> c.startsWith("JSESSIONID="))
                .findFirst().orElseThrow().toLowerCase(Locale.ROOT);
        assertTrue(cookie.contains("; secure"));
        assertTrue(cookie.contains("httponly"));
        assertTrue(cookie.contains("samesite=lax"));
    }
}

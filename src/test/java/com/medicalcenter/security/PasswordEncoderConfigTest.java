package com.medicalcenter.security;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.junit.jupiter.api.Assertions.*;

class PasswordEncoderConfigTest {
    private final PasswordEncoder encoder = new PasswordEncoderConfig().passwordEncoder();
    @Test void encodesWithBcryptAndChecksPasswords() {
        String hash = encoder.encode("synthetic password");
        assertTrue(hash.startsWith("{bcrypt}"));
        assertTrue(encoder.matches("synthetic password", hash));
        assertFalse(encoder.matches("wrong", hash));
    }
    @Test void usesDifferentRandomSalts() {
        assertNotEquals(encoder.encode("synthetic"), encoder.encode("synthetic"));
    }
    @Test void rejectsUnsafeUnknownAndMalformedFormats() {
        for (String hash : new String[]{"{noop}synthetic", "synthetic", "{sha256}abc", "{unknown}abc"})
            assertThrows(IllegalArgumentException.class, () -> encoder.matches("synthetic", hash));
        assertFalse(encoder.matches("synthetic", "{bcrypt}invalid"));
    }
    @Test void acceptsBcrypt2yAndDemoSeedRequiresProvidedHash() throws Exception {
        String sql = Files.readString(Path.of("scripts/sql/demo_data_corrected.sql"));
        String password = "synthetic random format test";
        String hash = encoder.encode(password).replace("{bcrypt}$2a$", "{bcrypt}$2y$");
        assertTrue(hash.startsWith("{bcrypt}$2y$"));
        assertTrue(encoder.matches(password, hash));
        assertTrue(sql.contains(":'demo_password_hash'"));
        assertFalse(sql.contains("{bcrypt}$2"));
    }
}

package com.medicalcenter.security;

import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class UsernameNormalizer {
    public String normalize(String username) {
        if (username == null) throw new IllegalArgumentException("Username is required");
        String normalized = username.strip().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty() || normalized.codePointCount(0, normalized.length()) > 50)
            throw new IllegalArgumentException("Username must contain 1 to 50 characters");
        return normalized;
    }
}

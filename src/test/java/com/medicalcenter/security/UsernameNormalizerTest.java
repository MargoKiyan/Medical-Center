package com.medicalcenter.security;

import java.util.Locale;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class UsernameNormalizerTest {
    private final UsernameNormalizer normalizer = new UsernameNormalizer();
    @Test void trimsAndLowercasesWithoutChangingInternalCharacters() {
        assertEquals("a b_c", normalizer.normalize(" \tA B_C \n"));
    }
    @Test void rejectsNullBlankAndOverlongValues() {
        assertThrows(IllegalArgumentException.class, () -> normalizer.normalize(null));
        assertThrows(IllegalArgumentException.class, () -> normalizer.normalize(" \t "));
        assertThrows(IllegalArgumentException.class, () -> normalizer.normalize("a".repeat(51)));
        assertEquals(50, normalizer.normalize("a".repeat(50)).length());
    }
    @Test void countsUnicodeCodePointsAfterCaseConversion() {
        assertEquals(50, normalizer.normalize("😀".repeat(50)).codePointCount(0, 100));
        assertThrows(IllegalArgumentException.class, () -> normalizer.normalize("İ".repeat(26)));
    }
    @Test void usesRootLocale() {
        Locale original = Locale.getDefault();
        try { Locale.setDefault(Locale.forLanguageTag("tr-TR")); assertEquals("i", normalizer.normalize("I")); }
        finally { Locale.setDefault(original); }
    }
}

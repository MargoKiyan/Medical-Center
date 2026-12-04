package com.medicalcenter.validation;

import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.time.Instant;
import static org.junit.jupiter.api.Assertions.*;

class MicrosecondPrecisionValidatorTest {
    private final MicrosecondPrecisionValidator validator=new MicrosecondPrecisionValidator();
    private static class Sample { @MicrosecondPrecision Instant value; Sample(Instant value) { this.value=value; } }
    @ParameterizedTest @ValueSource(strings={"2026-12-10T09:00:00Z","2026-12-10T09:00:00.000001Z","2026-12-10T09:00:00.123456Z","2026-12-10T09:00:00.999999Z"})
    void acceptsMicroseconds(String input) { assertTrue(validator.isValid(Instant.parse(input),null)); }
    @ParameterizedTest @ValueSource(strings={"2026-12-10T09:00:00.123456001Z","2026-12-10T09:00:00.123456499Z","2026-12-10T09:00:00.123456500Z","2026-12-10T09:00:00.999999999Z"})
    void rejectsExcessPrecision(String input) { assertFalse(validator.isValid(Instant.parse(input),null)); }
    @Test void allowsNull() { assertTrue(validator.isValid(null,null)); }
    @Test void annotationWorksViaJakartaValidator() {
        try (var factory=Validation.buildDefaultValidatorFactory()) {
            var v=factory.getValidator(); assertTrue(v.validate(new Sample(Instant.parse("2026-12-10T09:00:00Z"))).isEmpty());
            var violations=v.validate(new Sample(Instant.parse("2026-12-10T09:00:00.000000001Z"))); assertEquals(1,violations.size());
            assertEquals("value",violations.iterator().next().getPropertyPath().toString());
            assertTrue(v.validate(new Sample(null)).isEmpty());
        }
    }
}

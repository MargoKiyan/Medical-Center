package com.medicalcenter.validation;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.time.LocalTime;
import static org.junit.jupiter.api.Assertions.*;

class SecondPrecisionValidatorTest {
    private final SecondPrecisionValidator validator=new SecondPrecisionValidator();
    private static class Sample { @SecondPrecision LocalTime value; Sample(LocalTime value) { this.value=value; } }
    @ParameterizedTest @ValueSource(strings={"00:00:00","09:00:00","12:30:45","23:59:59"})
    void acceptsWholeSeconds(String input) { assertTrue(validator.isValid(LocalTime.parse(input),null)); }
    @ParameterizedTest @ValueSource(strings={"09:00:00.000000001","09:00:00.499999999","09:00:00.500000000","23:59:59.999999999"})
    void rejectsFractions(String input) { assertFalse(validator.isValid(LocalTime.parse(input),null)); }
    @Test void allowsNull() { assertTrue(validator.isValid(null,null)); }
    @Test void annotationWorksViaJakartaValidator() {
        try (var factory=Validation.buildDefaultValidatorFactory()) {
            Validator v=factory.getValidator(); assertTrue(v.validate(new Sample(LocalTime.NOON)).isEmpty());
            var violations=v.validate(new Sample(LocalTime.of(9,0,0,1))); assertEquals(1,violations.size());
            assertEquals("value",violations.iterator().next().getPropertyPath().toString());
            assertTrue(v.validate(new Sample(null)).isEmpty());
        }
    }
}

package com.medicalcenter.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.time.Instant;

public class MicrosecondPrecisionValidator implements ConstraintValidator<MicrosecondPrecision, Instant> {
    @Override public boolean isValid(Instant value, ConstraintValidatorContext context) {
        return value == null || value.getNano() % 1000 == 0;
    }
}

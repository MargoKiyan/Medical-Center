package com.medicalcenter.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.time.LocalTime;

public class SecondPrecisionValidator implements ConstraintValidator<SecondPrecision, LocalTime> {
    @Override public boolean isValid(LocalTime value, ConstraintValidatorContext context) {
        return value == null || value.getNano() == 0;
    }
}

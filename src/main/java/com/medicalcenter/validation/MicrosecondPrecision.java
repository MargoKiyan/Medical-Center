package com.medicalcenter.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = MicrosecondPrecisionValidator.class)
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER, ElementType.ANNOTATION_TYPE, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
public @interface MicrosecondPrecision {
    String message() default "Instant must have microsecond precision";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}

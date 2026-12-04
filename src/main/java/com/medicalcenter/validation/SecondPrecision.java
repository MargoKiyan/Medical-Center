package com.medicalcenter.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = SecondPrecisionValidator.class)
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER, ElementType.ANNOTATION_TYPE, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
public @interface SecondPrecision {
    String message() default "Time must have second precision";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}

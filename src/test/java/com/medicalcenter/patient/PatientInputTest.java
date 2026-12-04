package com.medicalcenter.patient;

import jakarta.validation.Validation;
import java.time.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PatientInputTest {
    private final jakarta.validation.Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
    @Test void acceptsValidInput() {
        var input=new PatientInput("X-1","Тестенко","Олена",null,LocalDate.of(1990,1,1),null,"000",null,null);
        assertTrue(validator.validate(input).isEmpty());
    }
    @Test void rejectsMissingRequiredFields() {
        var input=new PatientInput(" ","",null,null,null,null,"",null,null);
        assertTrue(validator.validate(input).size()>=5);
    }
    @Test void rejectsFutureDateAccordingToKyivCalendar() {
        var input=new PatientInput("X-1","Тестенко","Олена",null,LocalDate.now(ZoneId.of("Europe/Kyiv")).plusDays(1),null,"000",null,null);
        assertFalse(validator.validate(input).isEmpty());
    }
    @Test void rejectsLengthsBeyondSchema() {
        var input=new PatientInput("x".repeat(25),"Тестенко","Олена",null,LocalDate.of(1990,1,1),null,"000",null,null);
        assertFalse(validator.validate(input).isEmpty());
    }
}

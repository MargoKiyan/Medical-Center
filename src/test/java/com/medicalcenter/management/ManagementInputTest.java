package com.medicalcenter.management;

import com.medicalcenter.enums.UserRole;
import jakarta.validation.Validation;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ManagementInputTest {
    private final jakarta.validation.Validator validator=Validation.buildDefaultValidatorFactory().getValidator();
    @Test void rejectsExcessPrecisionAndNonpositiveDuration() {
        var input=new MedicalServiceManagementService.Input("Тест",null,new BigDecimal("1.001"),0);
        assertFalse(validator.validate(input).isEmpty());
    }
    @Test void neverIncludesPasswordInInputToString() {
        var input=new UserManagementService.CreateUser("synthetic","sensitive-synthetic-value",UserRole.DOCTOR);
        assertFalse(input.toString().contains(input.password()));
    }
    @Test void validatesRequiredSpecialtyName() {assertFalse(validator.validate(new SpecialtyService.Input(" ",null)).isEmpty());}
}

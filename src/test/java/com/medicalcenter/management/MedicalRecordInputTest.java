package com.medicalcenter.management;

import jakarta.validation.Validation;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class MedicalRecordInputTest {
    private static jakarta.validation.Validator validator;
    private static jakarta.validation.ValidatorFactory factory;
    @BeforeAll static void setup(){factory=Validation.buildDefaultValidatorFactory();validator=factory.getValidator();}
    @AfterAll static void close(){factory.close();}
    @Test void optionalFieldsCanBeNull(){assertTrue(validator.validate(new MedicalRecordService.Complete(null,null,"Результат",null,null,null)).isEmpty());}
    @Test void blankExaminationIsInvalid(){assertFalse(validator.validate(new MedicalRecordService.Complete(null,null," \n ",null,null,null)).isEmpty());}
    @Test void nullExaminationIsInvalid(){assertFalse(validator.validate(new MedicalRecordService.Complete(null,null,null,null,null,null)).isEmpty());}
    @Test void textLimitsAreEnforced(){assertTrue(validator.validate(new MedicalRecordService.Complete("x".repeat(10000),null,"x".repeat(20000),null,null,null)).isEmpty());assertFalse(validator.validate(new MedicalRecordService.Complete("x".repeat(10001),null,"ok",null,null,null)).isEmpty());}
    @Test void toStringDoesNotExposeClinicalText(){assertFalse(new MedicalRecordService.Complete("private symptom",null,"private exam",null,null,null).toString().contains("private"));}
}

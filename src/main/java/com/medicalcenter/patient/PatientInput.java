package com.medicalcenter.patient;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.medicalcenter.enums.Gender;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.ZoneId;

public record PatientInput(
        @NotBlank @Size(max=24) String cardNumber,
        @NotBlank @Size(max=100) String lastName,
        @NotBlank @Size(max=100) String firstName,
        @Size(max=100) String middleName,
        @NotNull LocalDate birthDate,
        Gender gender,
        @NotBlank @Size(max=20) String phone,
        @Email @Size(max=254) String email,
        @Size(max=255) String address) {
    @AssertTrue(message="Дата народження не може бути в майбутньому")
    @JsonIgnore public boolean isBirthDateValid() {
        return birthDate == null || !birthDate.isAfter(LocalDate.now(ZoneId.of("Europe/Kyiv")));
    }
}

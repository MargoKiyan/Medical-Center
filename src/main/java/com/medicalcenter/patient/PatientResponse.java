package com.medicalcenter.patient;

import com.medicalcenter.entity.Patient;
import com.medicalcenter.enums.Gender;
import java.time.*;

public record PatientResponse(Long id, String cardNumber, String lastName, String firstName, String middleName,
        LocalDate birthDate, int age, Gender gender, String phone, String email, String address,
        Instant createdAt, boolean active) {
    public static PatientResponse from(Patient p) {
        return new PatientResponse(p.getId(), p.getCardNumber(), p.getLastName(), p.getFirstName(), p.getMiddleName(),
                p.getBirthDate(), Period.between(p.getBirthDate(), LocalDate.now(ZoneId.of("Europe/Kyiv"))).getYears(),
                p.getGender(), p.getPhone(), p.getEmail(), p.getAddress(), p.getCreatedAt(), p.getActive());
    }
}

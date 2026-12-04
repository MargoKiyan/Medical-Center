package com.medicalcenter.patient;
public class PatientNotFoundException extends RuntimeException {
    public PatientNotFoundException() { super("Пацієнта не знайдено"); }
}

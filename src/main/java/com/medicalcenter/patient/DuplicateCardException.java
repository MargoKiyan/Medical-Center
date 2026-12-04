package com.medicalcenter.patient;
public class DuplicateCardException extends RuntimeException {
    public DuplicateCardException() { super("Номер медичної картки вже існує"); }
}

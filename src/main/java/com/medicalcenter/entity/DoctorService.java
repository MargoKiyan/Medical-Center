package com.medicalcenter.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import java.util.Objects;

@Entity
@Table(name = "doctor_services")
public class DoctorService {
    @EmbeddedId
    private DoctorServiceId id;

    @MapsId("doctorId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "doctor_id", nullable = false, updatable = false)
    private Doctor doctor;

    @MapsId("serviceId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_id", nullable = false, updatable = false)
    private MedicalService medicalService;

    @NotNull
    @Column(name = "is_active", nullable = false)
    private Boolean active = true;

    protected DoctorService() {}

    public DoctorService(Doctor doctor, MedicalService medicalService) {
        this.doctor = Objects.requireNonNull(doctor, "doctor");
        this.medicalService = Objects.requireNonNull(medicalService, "medicalService");
        if (doctor.getId() == null || medicalService.getId() == null)
            throw new IllegalArgumentException("Doctor and medical service must have identifiers");
        this.id = new DoctorServiceId(doctor.getId(), medicalService.getId());
    }

    public DoctorServiceId getId() { return id; }
    public Doctor getDoctor() { return doctor; }
    public MedicalService getMedicalService() { return medicalService; }
    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
}

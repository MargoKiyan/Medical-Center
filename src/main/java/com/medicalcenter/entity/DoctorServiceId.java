package com.medicalcenter.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class DoctorServiceId implements Serializable {
    private static final long serialVersionUID = 1L;

    @Column(name = "doctor_id", nullable = false)
    private Long doctorId;

    @Column(name = "service_id", nullable = false)
    private Long serviceId;

    protected DoctorServiceId() {}

    public DoctorServiceId(Long doctorId, Long serviceId) {
        this.doctorId = Objects.requireNonNull(doctorId, "doctorId");
        this.serviceId = Objects.requireNonNull(serviceId, "serviceId");
    }

    public Long getDoctorId() { return doctorId; }
    public Long getServiceId() { return serviceId; }

    @Override public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof DoctorServiceId that)) return false;
        return Objects.equals(doctorId, that.doctorId) && Objects.equals(serviceId, that.serviceId);
    }

    @Override public int hashCode() { return Objects.hash(doctorId, serviceId); }
}

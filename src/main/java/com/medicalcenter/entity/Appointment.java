package com.medicalcenter.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import com.medicalcenter.validation.MicrosecondPrecision;
import com.medicalcenter.enums.AppointmentStatus;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "appointments")
public class Appointment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumns({@JoinColumn(name = "doctor_id", referencedColumnName = "doctor_id", nullable = false),
            @JoinColumn(name = "service_id", referencedColumnName = "service_id", nullable = false)})
    private DoctorService doctorService;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @NotNull
    @MicrosecondPrecision
    @Column(name = "start_at", nullable = false)
    private Instant startAt;

    @NotNull
    @MicrosecondPrecision
    @Column(name = "end_at", nullable = false)
    private Instant endAt;

    @Column(name = "price_at_booking", nullable = false, precision = 10, scale = 2)
    private BigDecimal priceAtBooking;

    @Enumerated(EnumType.STRING)
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.VARCHAR)
    @Column(name = "status", nullable = false, length = 20)
    private AppointmentStatus status = AppointmentStatus.SCHEDULED;

    @Column(name = "notes", columnDefinition = "text")
    private String notes;

    @Column(name = "cancellation_reason", columnDefinition = "text")
    private String cancellationReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Appointment() {}

    public Appointment(Patient patient, DoctorService doctorService, User createdBy, Instant startAt, Instant endAt, BigDecimal priceAtBooking) {
        this.patient = patient;
        this.doctorService = doctorService;
        this.createdBy = createdBy;
        this.startAt = startAt;
        this.endAt = endAt;
        this.priceAtBooking = priceAtBooking;
    }

    @PrePersist
    private void initializeTimestamps() {
        createdAt = TemporalAuditSupport.normalize(Instant.now());
        updatedAt = createdAt;
    }

    @PreUpdate
    private void updateTimestamp() {
        updatedAt = TemporalAuditSupport.nondecreasingUpdate(Instant.now(), updatedAt, createdAt);
    }

    public Long getId() { return id; }
    public Patient getPatient() { return patient; }
    public void setPatient(Patient patient) { this.patient = patient; }
    public DoctorService getDoctorService() { return doctorService; }
    public void setDoctorService(DoctorService doctorService) { this.doctorService = doctorService; }
    public User getCreatedBy() { return createdBy; }
    public void setCreatedBy(User createdBy) { this.createdBy = createdBy; }
    public Instant getStartAt() { return startAt; }
    public void setStartAt(Instant startAt) { this.startAt = startAt; }
    public Instant getEndAt() { return endAt; }
    public void setEndAt(Instant endAt) { this.endAt = endAt; }
    public BigDecimal getPriceAtBooking() { return priceAtBooking; }
    public void setPriceAtBooking(BigDecimal priceAtBooking) { this.priceAtBooking = priceAtBooking; }
    public AppointmentStatus getStatus() { return status; }
    public void setStatus(AppointmentStatus status) { this.status = status; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getCancellationReason() { return cancellationReason; }
    public void setCancellationReason(String cancellationReason) { this.cancellationReason = cancellationReason; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}

package com.medicalcenter.entity;

import jakarta.persistence.*;
import com.medicalcenter.enums.AppointmentStatus;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "medical_records")
public class MedicalRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "appointment_id", nullable = false, unique = true)
    private Appointment appointment;

    @Column(name = "complaints", columnDefinition = "text")
    private String complaints;

    @Column(name = "anamnesis", columnDefinition = "text")
    private String anamnesis;

    @Column(name = "examination_results", nullable = false, columnDefinition = "text")
    private String examinationResults;

    @Column(name = "diagnosis", columnDefinition = "text")
    private String diagnosis;

    @Column(name = "recommendations", columnDefinition = "text")
    private String recommendations;

    @Column(name = "notes", columnDefinition = "text")
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected MedicalRecord() {}

    public MedicalRecord(Appointment appointment, String examinationResults) {
        this.appointment = appointment;
        this.examinationResults = examinationResults;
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
    public Appointment getAppointment() { return appointment; }
    public void setAppointment(Appointment appointment) { this.appointment = appointment; }
    public String getComplaints() { return complaints; }
    public void setComplaints(String complaints) { this.complaints = complaints; }
    public String getAnamnesis() { return anamnesis; }
    public void setAnamnesis(String anamnesis) { this.anamnesis = anamnesis; }
    public String getExaminationResults() { return examinationResults; }
    public void setExaminationResults(String examinationResults) { this.examinationResults = examinationResults; }
    public String getDiagnosis() { return diagnosis; }
    public void setDiagnosis(String diagnosis) { this.diagnosis = diagnosis; }
    public String getRecommendations() { return recommendations; }
    public void setRecommendations(String recommendations) { this.recommendations = recommendations; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}

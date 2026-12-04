package com.medicalcenter.repository;

import com.medicalcenter.entity.MedicalRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

/** Doctor-scoped lookup is not authorization; caller identity must be established by the service layer. */
public interface MedicalRecordRepository extends JpaRepository<MedicalRecord, Long>, org.springframework.data.jpa.repository.JpaSpecificationExecutor<MedicalRecord> {
    Optional<MedicalRecord> findByIdAndAppointment_DoctorService_Doctor_Id(Long id, Long doctorId);
    @EntityGraph(attributePaths={"appointment","appointment.patient","appointment.doctorService","appointment.doctorService.doctor","appointment.doctorService.medicalService"})
    Optional<MedicalRecord> findByAppointment_Id(Long appointmentId);
    boolean existsByAppointment_Id(Long appointmentId);
    @EntityGraph(attributePaths={"appointment","appointment.patient","appointment.doctorService","appointment.doctorService.doctor","appointment.doctorService.medicalService"})
    Page<MedicalRecord> findByAppointment_Patient_Id(Long patientId, Pageable pageable);
    @EntityGraph(attributePaths={"appointment","appointment.patient","appointment.doctorService","appointment.doctorService.doctor","appointment.doctorService.medicalService"})
    Page<MedicalRecord> findByAppointment_DoctorService_Doctor_Id(Long doctorId, Pageable pageable);
    @EntityGraph(attributePaths={"appointment","appointment.patient","appointment.doctorService","appointment.doctorService.doctor","appointment.doctorService.medicalService"})
    Page<MedicalRecord> findByAppointment_Patient_IdAndAppointment_DoctorService_Doctor_Id(Long patientId, Long doctorId, Pageable pageable);
    @EntityGraph(attributePaths={"appointment","appointment.patient","appointment.doctorService","appointment.doctorService.doctor","appointment.doctorService.medicalService"})
    Optional<MedicalRecord> findByAppointment_IdAndAppointment_DoctorService_Doctor_Id(Long appointmentId, Long doctorId);
}

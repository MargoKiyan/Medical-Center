package com.medicalcenter.repository;

import com.medicalcenter.entity.DoctorService;
import com.medicalcenter.entity.DoctorServiceId;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DoctorServiceRepository extends JpaRepository<DoctorService, DoctorServiceId> {
    List<DoctorService> findByDoctor_Id(Long doctorId);
    org.springframework.data.domain.Page<DoctorService> findByDoctor_Id(Long doctorId, org.springframework.data.domain.Pageable pageable);
    List<DoctorService> findByMedicalService_Id(Long serviceId);
    List<DoctorService> findByDoctor_IdAndActiveTrueAndDoctor_ActiveTrueAndMedicalService_ActiveTrue(Long doctorId);
    List<DoctorService> findByMedicalService_IdAndActiveTrueAndDoctor_ActiveTrueAndMedicalService_ActiveTrue(Long serviceId);
}

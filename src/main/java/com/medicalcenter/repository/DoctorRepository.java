package com.medicalcenter.repository;

import com.medicalcenter.entity.Doctor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.Optional;

public interface DoctorRepository extends JpaRepository<Doctor, Long>, JpaSpecificationExecutor<Doctor> {
    Optional<Doctor> findByUser_Id(Long userId);
    boolean existsByUser_Id(Long userId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Doctor d where d.id=:id")
    Optional<Doctor> lockById(@Param("id") Long id);
    @EntityGraph(attributePaths = "specialty")
    Page<Doctor> findAllByActive(boolean active, Pageable pageable);
    @EntityGraph(attributePaths = "specialty")
    Page<Doctor> findBySpecialty_IdAndActive(Long specialtyId, boolean active, Pageable pageable);
    @EntityGraph(attributePaths = "specialty")
    Page<Doctor> findByLastNameContainingIgnoreCaseAndActive(String lastName, boolean active, Pageable pageable);
}

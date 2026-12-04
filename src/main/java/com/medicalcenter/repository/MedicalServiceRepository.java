package com.medicalcenter.repository;

import com.medicalcenter.entity.MedicalService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.Optional;

public interface MedicalServiceRepository extends JpaRepository<MedicalService, Long>, JpaSpecificationExecutor<MedicalService> {
    Optional<MedicalService> findByName(String name);
    boolean existsByName(String name);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from MedicalService s where s.id=:id")
    Optional<MedicalService> lockById(@Param("id") Long id);
    Page<MedicalService> findAllByActive(boolean active, Pageable pageable);
    Page<MedicalService> findByNameContainingIgnoreCaseAndActive(String name, boolean active, Pageable pageable);
}

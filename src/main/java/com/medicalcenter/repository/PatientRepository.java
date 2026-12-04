package com.medicalcenter.repository;

import com.medicalcenter.entity.Patient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.Optional;

public interface PatientRepository extends JpaRepository<Patient, Long>, JpaSpecificationExecutor<Patient> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select p from Patient p where p.id=:id")
    Optional<Patient> lockById(@org.springframework.data.repository.query.Param("id") Long id);
    Optional<Patient> findByCardNumber(String cardNumber);
    boolean existsByCardNumber(String cardNumber);
    Page<Patient> findAllByActive(boolean active, Pageable pageable);
    Page<Patient> findByLastNameContainingIgnoreCaseAndActive(String lastName, boolean active, Pageable pageable);
}

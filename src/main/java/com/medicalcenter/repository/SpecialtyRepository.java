package com.medicalcenter.repository;

import com.medicalcenter.entity.Specialty;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.List;
import java.util.Optional;

public interface SpecialtyRepository extends JpaRepository<Specialty, Long>, JpaSpecificationExecutor<Specialty> {
    Optional<Specialty> findByName(String name);
    boolean existsByName(String name);
    List<Specialty> findAllByOrderByNameAsc();
}

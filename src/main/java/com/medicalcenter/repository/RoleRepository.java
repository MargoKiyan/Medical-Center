package com.medicalcenter.repository;

import com.medicalcenter.entity.Role;
import com.medicalcenter.enums.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByName(UserRole name);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Role r where r.name=:name")
    Optional<Role> lockByName(@Param("name") UserRole name);
}

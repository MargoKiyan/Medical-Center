package com.medicalcenter.entity;

import jakarta.persistence.*;
import com.medicalcenter.enums.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "roles")
public class Role {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Enumerated(EnumType.STRING)
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.VARCHAR)
    @Column(name = "name", nullable = false, length = 30)
    private UserRole name;

    @Column(name = "description", length = 255)
    private String description;

    protected Role() {}

    public Role(UserRole name) {
        this.name = name;
    }

    public Long getId() { return id; }
    public UserRole getName() { return name; }
    public void setName(UserRole name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}

package com.medicalcenter.repository;

import com.medicalcenter.entity.*;
import com.medicalcenter.enums.UserRole;
import java.math.BigDecimal;
import java.time.LocalDate;

abstract class DoctorRepositoryFixtures extends RepositoryPostgresTestSupport {
    Role role() { return em.createQuery("select r from Role r where r.name=:name",Role.class).setParameter("name",UserRole.DOCTOR).getSingleResult(); }
    Specialty specialty(String name) { var s=new Specialty(name); em.persist(s); return s; }
    Doctor doctor(String username,String surname,Specialty specialty,boolean active) {
        var u=new User(username,"synthetic-hash",role()); em.persist(u);
        var d=new Doctor(u,specialty,surname,"Тест",LocalDate.of(2020,1,1)); d.setActive(active); em.persist(d); return d;
    }
    MedicalService service(String name,boolean active) { var s=new MedicalService(name,new BigDecimal("125.50"),30);s.setActive(active);em.persist(s);return s; }
    DoctorService offer(Doctor d,MedicalService s,boolean active) { var o=new DoctorService(d,s);o.setActive(active);em.persist(o);return o; }
}

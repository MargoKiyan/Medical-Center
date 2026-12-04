package com.medicalcenter.repository;

import com.medicalcenter.entity.*;
import jakarta.persistence.Persistence;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import static org.junit.jupiter.api.Assertions.*;

class DoctorRepositoryPostgresTest extends DoctorRepositoryFixtures {
    @Autowired DoctorRepository doctors;
    Doctor first,second,archived; Specialty main,other;
    @BeforeEach void setup() {
        main=specialty("Тест терапія"); other=specialty("Тест кардіологія");
        first=doctor("doc_052_a","Коваленко",main,true); second=doctor("doc_052_b","КОВАЛЬ",other,true);
        archived=doctor("doc_052_c","ковальчук",main,false); flushAndClear();
    }
    Pageable page() { return PageRequest.of(0,20,Sort.by("lastName").and(Sort.by("id"))); }
    @Test void findsByUserId() { assertEquals(first.getId(),doctors.findByUser_Id(first.getUser().getId()).orElseThrow().getId()); assertTrue(doctors.findByUser_Id(Long.MAX_VALUE).isEmpty()); }
    @Test void checksProfileExistence() { assertTrue(doctors.existsByUser_Id(first.getUser().getId())); assertFalse(doctors.existsByUser_Id(Long.MAX_VALUE)); }
    @Test void filtersBySpecialtyAndActivity() { assertEquals(java.util.List.of(first.getId()),doctors.findBySpecialty_IdAndActive(main.getId(),true,page()).map(Doctor::getId).getContent()); assertEquals(java.util.List.of(archived.getId()),doctors.findBySpecialty_IdAndActive(main.getId(),false,page()).map(Doctor::getId).getContent()); }
    @Test void filtersActiveAndArchived() { assertEquals(2,doctors.findAllByActive(true,page()).getTotalElements()); assertEquals(1,doctors.findAllByActive(false,page()).getTotalElements()); }
    @Test void searchesUkrainianNamesCaseInsensitively() { assertEquals(2,doctors.findByLastNameContainingIgnoreCaseAndActive("кОВАЛ",true,page()).getTotalElements()); assertEquals(1,doctors.findByLastNameContainingIgnoreCaseAndActive("КОВАЛ",false,page()).getTotalElements()); }
    @Test void paginatesWithStableTieBreaker() { var result=doctors.findAllByActive(true,PageRequest.of(1,1,Sort.by("firstName").and(Sort.by("id")))); assertEquals(2,result.getTotalElements()); assertEquals(second.getId(),result.getContent().getFirst().getId()); }
    @Test void listFetchesSpecialtyWithoutFetchingAccount() {
        var d=doctors.findAllByActive(true,page()).getContent().getFirst(); var util=Persistence.getPersistenceUtil();
        assertTrue(util.isLoaded(d,"specialty")); assertFalse(util.isLoaded(d,"user"));
    }
}

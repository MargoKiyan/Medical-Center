package com.medicalcenter.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import static org.junit.jupiter.api.Assertions.*;

class MedicalServiceRepositoryPostgresTest extends DoctorRepositoryFixtures {
    @Autowired MedicalServiceRepository services;
    @BeforeEach void setup() { service("Консультація терапевта",true); service("консультація кардіолога",true); service("Консультація архівна",false); flushAndClear(); }
    Pageable page() { return PageRequest.of(0,10,Sort.by("id")); }
    @Test void findsByExactName() { assertTrue(services.findByName("Консультація терапевта").isPresent()); assertTrue(services.findByName("відсутня").isEmpty()); }
    @Test void checksExistence() { assertTrue(services.existsByName("Консультація терапевта")); assertFalse(services.existsByName("відсутня")); }
    @Test void findsPartialNameIgnoringCase() { assertEquals(2,services.findByNameContainingIgnoreCaseAndActive("КОНСУЛЬТАЦІЯ",true,page()).getTotalElements()); assertEquals(1,services.findByNameContainingIgnoreCaseAndActive("консультація",false,page()).getTotalElements()); }
    @Test void filtersActiveServices() { assertEquals(2,services.findAllByActive(true,page()).getTotalElements()); assertEquals(1,services.findAllByActive(false,page()).getTotalElements()); }
    @Test void paginationIsStable() { var result=services.findAllByActive(true,PageRequest.of(1,1,Sort.by("durationMinutes").and(Sort.by("id")))); assertEquals(2,result.getTotalElements()); assertEquals("консультація кардіолога",result.getContent().getFirst().getName()); }
}

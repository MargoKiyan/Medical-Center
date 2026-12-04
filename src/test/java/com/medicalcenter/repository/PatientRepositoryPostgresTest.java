package com.medicalcenter.repository;

import com.medicalcenter.entity.Patient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class PatientRepositoryPostgresTest extends RepositoryPostgresTestSupport {
    @Autowired PatientRepository patients;
    private static Patient patient(String card,String name,boolean active) {
        var p=new Patient(card,name,"Тест",LocalDate.of(1990,1,1),"000"); p.setActive(active); return p;
    }
    @BeforeEach void fixtures() {
        em.persist(patient("R-001","Коваленко",true));
        em.persist(patient("R-002","КОВАЛЬ",true));
        em.persist(patient("R-003","ковальчук",false));
        em.persist(patient("R-004","Alpha%Literal",true));
        em.persist(patient("R-005","Alpha_Literal",true));
        em.persist(patient("R-006","AlphaXLiteral",true));
        flushAndClear();
    }
    private Pageable sorted() { return PageRequest.of(0,20,Sort.by("cardNumber").and(Sort.by("id"))); }
    @Test void savesAndReadsPatientAfterClear() {
        Patient p=patients.saveAndFlush(patient("R-007","Новий",true)); Long id=p.getId(); em.clear();
        assertEquals("Новий",patients.findById(id).orElseThrow().getLastName());
    }
    @Test void findsPatientByCardNumber() { assertEquals("Коваленко",patients.findByCardNumber("R-001").orElseThrow().getLastName()); }
    @Test void checksCardNumberExistence() { assertTrue(patients.existsByCardNumber("R-002")); assertFalse(patients.existsByCardNumber("R-999")); }
    @Test void searchesUkrainianNamesCaseInsensitively() {
        var result=patients.findByLastNameContainingIgnoreCaseAndActive("кОВАЛ",true,sorted());
        assertEquals(java.util.List.of("R-001","R-002"),result.map(Patient::getCardNumber).getContent());
    }
    @Test void filtersActiveAndArchivedPatients() {
        assertEquals(5,patients.findAllByActive(true,sorted()).getTotalElements());
        assertEquals(java.util.List.of("R-003"),patients.findAllByActive(false,sorted()).map(Patient::getCardNumber).getContent());
        assertEquals(java.util.List.of("R-003"),patients.findByLastNameContainingIgnoreCaseAndActive("КОВАЛ",false,sorted()).map(Patient::getCardNumber).getContent());
    }
    @Test void searchTreatsPercentLiterally() { assertEquals(java.util.List.of("R-004"),patients.findByLastNameContainingIgnoreCaseAndActive("%",true,sorted()).map(Patient::getCardNumber).getContent()); }
    @Test void searchTreatsUnderscoreLiterally() { assertEquals(java.util.List.of("R-005"),patients.findByLastNameContainingIgnoreCaseAndActive("_",true,sorted()).map(Patient::getCardNumber).getContent()); }
    @Test void paginationUsesStableOrder() {
        var page=patients.findAllByActive(true,PageRequest.of(1,2,Sort.by("cardNumber").and(Sort.by("id"))));
        assertEquals(5,page.getTotalElements()); assertEquals(java.util.List.of("R-004","R-005"),page.map(Patient::getCardNumber).getContent());
    }
    @Test void searchResultsArePaginatedInDeterministicOrder() {
        var page=patients.findByLastNameContainingIgnoreCaseAndActive("ковал",true,
                PageRequest.of(1,1,Sort.by("cardNumber").and(Sort.by("id"))));
        assertEquals(2,page.getTotalElements()); assertEquals(2,page.getTotalPages());
        assertEquals(java.util.List.of("R-002"),page.map(Patient::getCardNumber).getContent());
    }
    @Test void missingQueriesReturnEmpty() {
        assertTrue(patients.findByCardNumber("R-999").isEmpty());
        assertTrue(patients.findByLastNameContainingIgnoreCaseAndActive("Несуществ",true,sorted()).isEmpty());
    }
}

package com.medicalcenter.repository;

import com.medicalcenter.entity.*;
import jakarta.persistence.Persistence;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import static org.junit.jupiter.api.Assertions.*;

class MedicalRecordRepositoryPostgresTest extends AppointmentRepositoryFixtures {
    @Autowired MedicalRecordRepository records;
    MedicalRecord r1,r2,r3;
    @BeforeEach void createRecords() { r1=new MedicalRecord(em.find(Appointment.class,a1.getId()),"Synthetic 1"); r2=new MedicalRecord(em.find(Appointment.class,a2.getId()),"Synthetic 2"); r3=new MedicalRecord(em.find(Appointment.class,a3.getId()),"Synthetic 3"); em.persist(r1); em.persist(r2); em.persist(r3); flushAndClear(); }
    Pageable page() { return PageRequest.of(0,20,Sort.by("appointment.startAt").and(Sort.by("id"))); }
    @Test void savesAndReadsRecord() { assertEquals("Synthetic 1",records.findById(r1.getId()).orElseThrow().getExaminationResults()); }
    @Test void findsByAppointmentId() { assertEquals(r1.getId(),records.findByAppointment_Id(a1.getId()).orElseThrow().getId()); }
    @Test void checksExistence() { assertTrue(records.existsByAppointment_Id(a1.getId())); assertFalse(records.existsByAppointment_Id(Long.MAX_VALUE)); }
    @Test void findsPatientHistory() { assertEquals(2,records.findByAppointment_Patient_Id(p1.getId(),page()).getTotalElements()); }
    @Test void findsDoctorRecords() { assertEquals(2,records.findByAppointment_DoctorService_Doctor_Id(d1.getId(),page()).getTotalElements()); }
    @Test void filtersPatientAndDoctor() { assertEquals(2,records.findByAppointment_Patient_IdAndAppointment_DoctorService_Doctor_Id(p1.getId(),d1.getId(),page()).getTotalElements()); assertTrue(records.findByAppointment_Patient_IdAndAppointment_DoctorService_Doctor_Id(p1.getId(),d2.getId(),page()).isEmpty()); }
    @Test void restrictsAppointmentLookupToDoctor() { assertEquals(r1.getId(),records.findByAppointment_IdAndAppointment_DoctorService_Doctor_Id(a1.getId(),d1.getId()).orElseThrow().getId()); assertTrue(records.findByAppointment_IdAndAppointment_DoctorService_Doctor_Id(a1.getId(),d2.getId()).isEmpty()); }
    @Test void paginatesByAppointmentTimeAndId() { var result=records.findByAppointment_Patient_Id(p1.getId(),PageRequest.of(1,1,Sort.by("appointment.startAt").and(Sort.by("id")))); assertEquals(2,result.getTotalElements()); assertEquals(r2.getId(),result.getContent().getFirst().getId()); }
    @Test void missingRecordReturnsEmpty() { assertTrue(records.findByAppointment_Id(Long.MAX_VALUE).isEmpty()); }
    @Test void historyFetchesGraphWithoutCreator() { var r=records.findByAppointment_Id(a1.getId()).orElseThrow(); var u=Persistence.getPersistenceUtil(); assertTrue(u.isLoaded(r,"appointment")); assertTrue(u.isLoaded(r.getAppointment(),"patient")); assertTrue(u.isLoaded(r.getAppointment(),"doctorService")); assertFalse(u.isLoaded(r.getAppointment(),"createdBy")); }
}

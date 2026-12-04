package com.medicalcenter.repository;

import com.medicalcenter.entity.*;
import jakarta.persistence.Persistence;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import static org.junit.jupiter.api.Assertions.*;

class RepositoryFetchPlanPostgresTest extends AppointmentRepositoryFixtures {
    @Autowired AppointmentRepository appointments;
    @Autowired MedicalRecordRepository records;
    @Autowired DoctorRepository doctors;
    @Autowired UserRepository users;
    Statistics stats;
    @BeforeEach void enableStats() {
        em.persist(new MedicalRecord(em.find(Appointment.class,a1.getId()),"Synthetic one"));
        em.persist(new MedicalRecord(em.find(Appointment.class,a2.getId()),"Synthetic two"));
        flushAndClear(); stats=em.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        stats.setStatisticsEnabled(true); stats.clear();
    }
    @org.junit.jupiter.api.AfterEach void disableStats() { stats.setStatisticsEnabled(false); }
    @Test void patientAppointmentPageFetchesRequiredGraphWithoutNPlusOne() {
        var result=appointments.findByPatient_Id(p1.getId(),PageRequest.of(0,1,Sort.by("startAt").and(Sort.by("id"))));
        assertEquals(2,result.getTotalElements()); var a=result.getContent().getFirst();
        assertTrue(Persistence.getPersistenceUtil().isLoaded(a,"patient"));
        assertTrue(Persistence.getPersistenceUtil().isLoaded(a,"doctorService"));
        a.getPatient().getLastName(); a.getDoctorService().getDoctor().getLastName(); a.getDoctorService().getMedicalService().getName();
        assertFalse(Persistence.getPersistenceUtil().isLoaded(a,"createdBy"));
        assertEquals(2,stats.getPrepareStatementCount(),"page and count only");
    }
    @Test void medicalHistoryPageFetchesRequiredGraphWithoutNPlusOne() {
        var result=records.findByAppointment_Patient_Id(p1.getId(),PageRequest.of(0,1,Sort.by("appointment.startAt").and(Sort.by("id"))));
        assertEquals(2,result.getTotalElements()); var a=result.getContent().getFirst().getAppointment();
        a.getPatient().getLastName(); a.getDoctorService().getDoctor().getLastName(); a.getDoctorService().getMedicalService().getName();
        assertFalse(Persistence.getPersistenceUtil().isLoaded(a,"createdBy"));
        assertEquals(2,stats.getPrepareStatementCount(),"page and count only");
    }
    @Test void doctorPageFetchesSpecialtyWithoutUser() {
        var result=doctors.findAllByActive(true,PageRequest.of(0,1,Sort.by("id")));
        assertEquals(2,result.getTotalElements()); var d=result.getContent().getFirst(); d.getSpecialty().getName();
        assertFalse(Persistence.getPersistenceUtil().isLoaded(d,"user")); assertEquals(2,stats.getPrepareStatementCount());
    }
    @Test void multipleAppointmentsDoNotIssuePerRowAssociationQueries() {
        var result=appointments.findByPatient_Id(p1.getId(),PageRequest.of(0,2,Sort.by("startAt").and(Sort.by("id"))));
        assertEquals(2,result.getTotalElements()); assertEquals(2,result.getNumberOfElements());
        result.forEach(a->{a.getPatient().getLastName(); a.getDoctorService().getDoctor().getLastName(); a.getDoctorService().getMedicalService().getName();});
        assertEquals(2,stats.getPrepareStatementCount(),"page and count without extra per-row queries");
    }
    @Test void multipleMedicalRecordsDoNotIssuePerRowAssociationQueries() {
        var result=records.findByAppointment_Patient_Id(p1.getId(),PageRequest.of(0,2,Sort.by("appointment.startAt").and(Sort.by("id"))));
        assertEquals(2,result.getTotalElements()); assertEquals(2,result.getNumberOfElements());
        result.forEach(r->{var a=r.getAppointment(); a.getPatient().getLastName(); a.getDoctorService().getDoctor().getLastName(); a.getDoctorService().getMedicalService().getName();});
        assertEquals(2,stats.getPrepareStatementCount(),"page and count without extra per-row queries");
    }
    @Test void usernameLookupFetchesRoleInSingleQuery() {
        var u=users.findByUsername("appt_repo_doc_a").orElseThrow(); u.getRole().getName();
        assertTrue(Persistence.getPersistenceUtil().isLoaded(u,"role")); assertEquals(1,stats.getPrepareStatementCount());
    }
}

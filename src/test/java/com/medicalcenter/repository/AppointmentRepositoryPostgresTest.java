package com.medicalcenter.repository;

import com.medicalcenter.entity.*;
import com.medicalcenter.enums.AppointmentStatus;
import jakarta.persistence.Persistence;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import org.springframework.jdbc.core.JdbcTemplate;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;

class AppointmentRepositoryPostgresTest extends AppointmentRepositoryFixtures {
    @Autowired AppointmentRepository appointments;
    @Autowired JdbcTemplate jdbc;
    Pageable page() { return PageRequest.of(0,20,Sort.by("startAt").and(Sort.by("id"))); }
    @Test void savesAndReads() { var x=appointments.saveAndFlush(new Appointment(em.find(Patient.class,p2.getId()),em.find(DoctorService.class,offer1.getId()),em.find(User.class,creator.getId()),start.plusSeconds(7200),start.plusSeconds(9000),java.math.BigDecimal.ONE)); Long id=x.getId(); em.clear(); assertEquals(id,appointments.findById(id).orElseThrow().getId()); }
    @Test void findsByPatient() { assertEquals(2,appointments.findByPatient_Id(p1.getId(),page()).getTotalElements()); assertTrue(appointments.existsByPatient_Id(p1.getId())); }
    @Test void findsByDoctor() { assertEquals(2,appointments.findByDoctorService_Doctor_Id(d1.getId(),page()).getTotalElements()); assertTrue(appointments.existsByDoctorService_Doctor_Id(d1.getId())); }
    @Test void findsByService() { assertEquals(3,appointments.findByDoctorService_MedicalService_Id(service.getId(),page()).getTotalElements()); }
    @Test void filtersByStatus() { assertEquals(1,appointments.findByStatus(AppointmentStatus.COMPLETED,page()).getTotalElements()); }
    @Test void filtersByPatientAndDoctorStatus() { assertEquals(1,appointments.findByPatient_IdAndStatus(p1.getId(),AppointmentStatus.COMPLETED,page()).getTotalElements()); assertEquals(1,appointments.findByDoctorService_Doctor_IdAndStatus(d1.getId(),AppointmentStatus.COMPLETED,page()).getTotalElements()); }
    @Test void findsStartWithinInterval() { assertEquals(3,appointments.findByStartAtGreaterThanEqualAndStartAtLessThan(start,start.plusSeconds(3600),page()).getTotalElements()); assertEquals(2,appointments.findByDoctorService_Doctor_IdAndStartAtGreaterThanEqualAndStartAtLessThan(d1.getId(),start,start.plusSeconds(3600),page()).getTotalElements()); assertEquals(1,appointments.findByDoctorService_Doctor_IdAndStatusAndStartAtGreaterThanEqualAndStartAtLessThan(d1.getId(),AppointmentStatus.COMPLETED,start,start.plusSeconds(3600),page()).getTotalElements()); }
    @Test void excludesUpperBound() { assertEquals(2,appointments.findByStartAtGreaterThanEqualAndStartAtLessThan(start,start.plusSeconds(1800),page()).getTotalElements()); }
    @Test void findsEarlierStartThatOverlaps() { assertEquals(2,appointments.findByStartAtLessThanAndEndAtGreaterThan(start.plusSeconds(600),start.plusSeconds(300),page()).getTotalElements()); assertEquals(0,appointments.findByStartAtGreaterThanEqualAndStartAtLessThan(start.plusSeconds(300),start.plusSeconds(600),page()).getTotalElements()); }
    @Test void detectsDoctorConflict() { assertTrue(appointments.existsDoctorConflict(d1.getId(),start,start.plusSeconds(1))); }
    @Test void detectsPatientConflict() { assertTrue(appointments.existsPatientConflict(p1.getId(),start,start.plusSeconds(1))); }
    @Test void adjacentIntervalsAreNotConflicts() { assertFalse(appointments.existsDoctorConflict(d1.getId(),start.minusSeconds(600),start)); assertFalse(appointments.existsPatientConflict(p1.getId(),start.minusSeconds(600),start)); }
    @Test void cancelledDoesNotConflict() { Appointment a=em.find(Appointment.class,a1.getId()); a.setStatus(AppointmentStatus.CANCELLED); a.setCancellationReason("Test"); em.flush(); assertFalse(appointments.existsDoctorConflict(d1.getId(),start,start.plusSeconds(1))); assertFalse(appointments.existsPatientConflict(p1.getId(),start,start.plusSeconds(1))); }
    @Test void noShowDoesNotConflict() { Appointment a=em.find(Appointment.class,a1.getId()); a.setStatus(AppointmentStatus.NO_SHOW); em.flush(); assertFalse(appointments.existsDoctorConflict(d1.getId(),start,start.plusSeconds(1))); assertFalse(appointments.existsPatientConflict(p1.getId(),start,start.plusSeconds(1))); }
    @ParameterizedTest @EnumSource(value=AppointmentStatus.class,names={"SCHEDULED","ARRIVED","IN_PROGRESS","COMPLETED"})
    void activeStatusesConflictForDoctorAndPatient(AppointmentStatus status) {
        Appointment a=em.find(Appointment.class,a1.getId()); a.setStatus(status); em.flush();
        assertTrue(appointments.existsDoctorConflict(d1.getId(),start,start.plusSeconds(1)));
        assertTrue(appointments.existsPatientConflict(p1.getId(),start,start.plusSeconds(1)));
    }
    @Test void completedStillConflicts() { assertTrue(appointments.existsDoctorConflict(d1.getId(),start.plusSeconds(1800),start.plusSeconds(1801))); assertTrue(appointments.existsPatientConflict(p1.getId(),start.plusSeconds(1800),start.plusSeconds(1801))); }
    @Test void excludesCurrentAppointment() { assertFalse(appointments.existsDoctorConflictExcludingAppointment(d1.getId(),start,start.plusSeconds(1),a1.getId())); assertFalse(appointments.existsPatientConflictExcludingAppointment(p1.getId(),start,start.plusSeconds(1),a1.getId())); }
    @Test void exclusionStillFindsOtherConflict() { assertTrue(appointments.existsDoctorConflictExcludingAppointment(d1.getId(),start,start.plusSeconds(3600),a1.getId())); assertTrue(appointments.existsPatientConflictExcludingAppointment(p1.getId(),start,start.plusSeconds(3600),a1.getId())); }
    @Test void stablePaginationAndCount() { var result=appointments.findByPatient_Id(p1.getId(),PageRequest.of(1,1,Sort.by("startAt").and(Sort.by("id")))); assertEquals(2,result.getTotalElements()); assertEquals(a2.getId(),result.getContent().getFirst().getId()); }
    @Test void preservesMicrosecondsInQueryAndDatabase() { Instant stored=jdbc.queryForObject("select start_at from appointments where id=?",(rs,n)->rs.getObject(1,OffsetDateTime.class).toInstant(),a1.getId()); assertEquals(start,stored); assertEquals(2,appointments.findByStartAtGreaterThanEqualAndStartAtLessThan(start,start.plusNanos(1000),page()).getTotalElements()); assertEquals(0,appointments.findByStartAtGreaterThanEqualAndStartAtLessThan(start.plusNanos(1000),start.plusNanos(2000),page()).getTotalElements()); }
    @Test void missingValuesReturnEmpty() { assertTrue(appointments.findByPatient_Id(Long.MAX_VALUE,page()).isEmpty()); assertFalse(appointments.existsByPatient_Id(Long.MAX_VALUE)); assertFalse(appointments.existsByDoctorService_Doctor_Id(Long.MAX_VALUE)); }
    @Test void listGraphLoadsRequiredAssociationsWithoutCreator() { var a=appointments.findByPatient_Id(p1.getId(),page()).getContent().getFirst(); var u=Persistence.getPersistenceUtil(); assertTrue(u.isLoaded(a,"patient")); assertTrue(u.isLoaded(a,"doctorService")); assertTrue(u.isLoaded(a.getDoctorService(),"doctor")); assertTrue(u.isLoaded(a.getDoctorService(),"medicalService")); assertFalse(u.isLoaded(a,"createdBy")); }
    @Test void confirmsJvmZoneWhenRequested() { String expected=System.getProperty("test.expectedZone"); if(expected!=null) assertEquals(expected,ZoneId.systemDefault().getId()); }
}

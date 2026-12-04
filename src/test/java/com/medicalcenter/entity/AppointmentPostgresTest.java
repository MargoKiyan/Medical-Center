package com.medicalcenter.entity;

import com.medicalcenter.enums.AppointmentStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class AppointmentPostgresTest extends AppointmentTestSupport {
    @Test void savesAndFindsAppointment() { var a=createAppointment(); Long id=a.getId(); em.clear(); assertNotNull(em.find(Appointment.class,id)); }
    @Test void linksPatient() { var a=createAppointment(); Long id=a.getId(), expected=patient.getId(); em.clear(); assertEquals(expected,em.find(Appointment.class,id).getPatient().getId()); }
    @Test void linksCreator() { var a=createAppointment(); Long id=a.getId(), expected=user.getId(); em.clear(); assertEquals(expected,em.find(Appointment.class,id).getCreatedBy().getId()); }
    @Test void linksCompositeDoctorService() { var a=createAppointment(); Long id=a.getId(); var expected=offer.getId(); em.clear(); assertEquals(expected,em.find(Appointment.class,id).getDoctorService().getId()); }
    @ParameterizedTest @EnumSource(AppointmentStatus.class) void persistsEveryStatus(AppointmentStatus status) {
        var a=new Appointment(patient,offer,user,start,end,new BigDecimal("125.50")); a.setStatus(status);
        if(status==AppointmentStatus.CANCELLED) a.setCancellationReason("Test");
        em.persist(a); em.flush(); Long id=a.getId(); em.clear();
        assertEquals(status,em.find(Appointment.class,id).getStatus());
        assertEquals(status.name(),jdbc.queryForObject("select status from appointments where id=?",String.class,id));
    }
    @Test void preservesMoneyExactly() { var a=createAppointment(); Long id=a.getId(); em.clear(); assertEquals(new BigDecimal("125.50"),em.find(Appointment.class,id).getPriceAtBooking()); }
    @Test void preservesMicrosecondInstants() { var a=createAppointment(); Long id=a.getId(); em.clear(); assertEquals(start,em.find(Appointment.class,id).getStartAt()); assertEquals(end,em.find(Appointment.class,id).getEndAt()); }
    @Test void defaultsToScheduled() { var a=createAppointment(); Long id=a.getId(); em.clear(); assertEquals(AppointmentStatus.SCHEDULED,em.find(Appointment.class,id).getStatus()); }
    @Test void retainsBookingPriceAfterCatalogChange() { var a=createAppointment(); Long id=a.getId(); service.setPrice(new BigDecimal("500.00")); em.flush(); em.clear(); assertEquals(new BigDecimal("125.50"),em.find(Appointment.class,id).getPriceAtBooking()); }
    @Test void rejectsInvalidDoctorServicePair() { dbError("23503","fk_appointments_doctor_service",()->insertAppointment(patient.getId(),doctor.getId(),Long.MAX_VALUE,start,end,BigDecimal.ONE,"SCHEDULED",null)); }
    @Test void rejectsInvalidTimeInterval() { dbError("23514","chk_appointments_interval",()->insertAppointment(patient.getId(),doctor.getId(),service.getId(),end,start,BigDecimal.ONE,"SCHEDULED",null)); }
    @Test void rejectsNegativePrice() { dbError("23514","chk_appointments_price",()->insertAppointment(patient.getId(),doctor.getId(),service.getId(),start,end,new BigDecimal("-1"),"SCHEDULED",null)); }
    @Test void rejectsOverlappingDoctorAppointments() { createAppointment(); var p=new Patient("appt-test-2","Test","Other",LocalDate.of(1990,1,1),"000"); em.persist(p); dbError("23P01","excl_appointments_doctor_overlap",()->insertAppointment(p.getId(),doctor.getId(),service.getId(),start,end,BigDecimal.ONE,"SCHEDULED",null)); }
    @Test void rejectsOverlappingPatientAppointments() {
        createAppointment(); var u=new User("appt_other","hash",role); em.persist(u); var d=new Doctor(u,specialty,"Other","Doctor",LocalDate.of(2020,1,1)); em.persist(d); em.persist(new DoctorService(d,service)); em.flush();
        dbError("23P01","excl_appointments_patient_overlap",()->insertAppointment(patient.getId(),d.getId(),service.getId(),start,end,BigDecimal.ONE,"SCHEDULED",null));
    }
    @Test void acceptsAdjacentIntervals() { createAppointment(); insertAppointment(patient.getId(),doctor.getId(),service.getId(),end,end.plusSeconds(1800),BigDecimal.ONE,"SCHEDULED",null); assertEquals(2,jdbc.queryForObject("select count(*) from appointments where patient_id=?",Integer.class,patient.getId())); }
    @ParameterizedTest @org.junit.jupiter.params.provider.EnumSource(value=AppointmentStatus.class,names={"CANCELLED","NO_SHOW"}) void inactiveStatusesDoNotBlockIntervals(AppointmentStatus status) { createAppointment(); insertAppointment(patient.getId(),doctor.getId(),service.getId(),start,end,BigDecimal.ONE,status.name(),status==AppointmentStatus.CANCELLED?"Test":null); }
    @Test void rejectsCancellationWithoutReason() { dbError("23514","chk_appointments_cancellation",()->insertAppointment(patient.getId(),doctor.getId(),service.getId(),start,end,BigDecimal.ONE,"CANCELLED",null)); }
    @Test void updatesTimestampAndPreservesCreatedAt() throws InterruptedException { var a=createAppointment(); var created=a.getCreatedAt(); var updated=a.getUpdatedAt(); Thread.sleep(5); a.setNotes("Updated"); em.flush(); Long id=a.getId(); em.clear(); var saved=em.find(Appointment.class,id); assertEquals(created,saved.getCreatedAt()); assertTrue(saved.getUpdatedAt().isAfter(updated)); }
}

package com.medicalcenter.entity;

import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;

class TemporalPrecisionValidationPostgresTest extends AppointmentTestSupport {
    private final LocalDate date=LocalDate.of(2026,12,10);
    private void violation(String path,Runnable action) {
        var ex=assertThrows(ConstraintViolationException.class,action::run);
        assertTrue(ex.getConstraintViolations().stream().anyMatch(v->v.getPropertyPath().toString().equals(path)));
    }
    private DoctorSchedule schedule(LocalTime a, LocalTime b) { return new DoctorSchedule(doctor,date,a,b); }
    private Appointment appointment(Instant a,Instant b) { return new Appointment(patient,offer,user,a,b,new BigDecimal("125.50")); }
    @Test void savesScheduleWithoutRounding() {
        var s=schedule(LocalTime.of(9,0),LocalTime.of(10,0)); em.persist(s); em.flush(); Long id=s.getId();
        assertEquals(LocalTime.of(9,0),jdbc.queryForObject("select start_time from doctor_schedules where id=?",(rs,n)->rs.getObject(1,LocalTime.class),id));
        em.clear(); assertEquals(LocalTime.of(10,0),em.find(DoctorSchedule.class,id).getEndTime());
    }
    @Test void rejectsFractionalScheduleStart() { var s=schedule(LocalTime.of(9,0,0,1),LocalTime.of(10,0)); violation("startTime",()->{em.persist(s);em.flush();}); }
    @Test void rejectsFractionalScheduleEnd() { var s=schedule(LocalTime.of(9,0),LocalTime.of(10,0,0,1)); violation("endTime",()->{em.persist(s);em.flush();}); }
    @Test void rejectsFractionalMidnightBoundary() { var s=schedule(LocalTime.of(23,0),LocalTime.MAX); violation("endTime",()->{em.persist(s);em.flush();}); }
    @Test void savesMicrosecondInstantWithoutRounding() {
        var a=appointment(start,end); em.persist(a); em.flush(); Long id=a.getId();
        assertEquals(start,jdbc.queryForObject("select start_at from appointments where id=?",(rs,n)->rs.getObject(1,OffsetDateTime.class).toInstant(),id));
        em.clear(); assertEquals(start,em.find(Appointment.class,id).getStartAt());
    }
    @Test void rejectsExcessStartPrecision() { var a=appointment(start.plusNanos(1),end); violation("startAt",()->{em.persist(a);em.flush();}); }
    @Test void rejectsExcessEndPrecision() { var a=appointment(start,end.plusNanos(1)); violation("endAt",()->{em.persist(a);em.flush();}); }
    @Test void rejectsInvalidScheduleUpdateAndKeepsStoredValue() {
        var s=schedule(LocalTime.of(9,0),LocalTime.of(10,0)); em.persist(s); em.flush(); Long id=s.getId();
        s.setStartTime(LocalTime.of(9,0,0,1)); violation("startTime",em::flush);
        assertEquals(LocalTime.of(9,0),jdbc.queryForObject("select start_time from doctor_schedules where id=?",(rs,n)->rs.getObject(1,LocalTime.class),id));
    }
    @Test void rejectsInvalidAppointmentUpdateAndKeepsStoredValue() {
        var a=appointment(start,end); em.persist(a); em.flush(); Long id=a.getId();
        a.setEndAt(end.plusNanos(1)); violation("endAt",em::flush);
        assertEquals(end,jdbc.queryForObject("select end_at from appointments where id=?",(rs,n)->rs.getObject(1,OffsetDateTime.class).toInstant(),id));
    }
}

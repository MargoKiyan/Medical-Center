package com.medicalcenter.repository;

import com.medicalcenter.entity.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;

class DoctorScheduleRepositoryPostgresTest extends DoctorRepositoryFixtures {
    @Autowired DoctorScheduleRepository schedules;
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
    Doctor doctor,other; final LocalDate day=LocalDate.of(2026,12,10);
    @BeforeEach void setup() {
        Specialty sp=specialty("Schedule test specialty"); doctor=doctor("schedule_doc_a","А",sp,true); other=doctor("schedule_doc_b","Б",sp,true);
        em.persist(new DoctorSchedule(doctor,day,LocalTime.of(13,0),LocalTime.of(17,0)));
        em.persist(new DoctorSchedule(doctor,day,LocalTime.of(9,0),LocalTime.of(12,0)));
        em.persist(new DoctorSchedule(doctor,day.plusDays(2),LocalTime.of(8,0),LocalTime.of(10,0)));
        em.persist(new DoctorSchedule(doctor,day.minusDays(1),LocalTime.of(8,0),LocalTime.of(10,0)));
        flushAndClear();
    }
    boolean contains(LocalDate d,LocalTime a,LocalTime b) { return schedules.existsByDoctor_IdAndWorkDateAndStartTimeLessThanEqualAndEndTimeGreaterThanEqual(doctor.getId(),d,a,b); }
    boolean overlaps(Long id,LocalDate d,LocalTime a,LocalTime b) { return schedules.existsByDoctor_IdAndWorkDateAndStartTimeLessThanAndEndTimeGreaterThan(id,d,b,a); }
    @Test void findsOrderedSchedulesByDate() { assertEquals(java.util.List.of(LocalTime.of(9,0),LocalTime.of(13,0)),schedules.findByDoctor_IdAndWorkDateOrderByStartTimeAsc(doctor.getId(),day).stream().map(DoctorSchedule::getStartTime).toList()); }
    @Test void findsInclusiveDateRangeInChronologicalOrder() { var result=schedules.findByDoctor_IdAndWorkDateBetweenOrderByWorkDateAscStartTimeAsc(doctor.getId(),day,day.plusDays(2)); assertEquals(java.util.List.of(day,day,day.plusDays(2)),result.stream().map(DoctorSchedule::getWorkDate).toList()); assertEquals(java.util.List.of(LocalTime.of(9,0),LocalTime.of(13,0),LocalTime.of(8,0)),result.stream().map(DoctorSchedule::getStartTime).toList()); }
    @Test void findsContainedIntervalIncludingBoundaries() { assertTrue(contains(day,LocalTime.of(9,0),LocalTime.of(12,0))); assertTrue(contains(day,LocalTime.of(10,0),LocalTime.of(11,0))); assertFalse(contains(day,LocalTime.of(11,0),LocalTime.of(14,0))); }
    @Test void detectsPartialAndCompleteOverlaps() { assertTrue(overlaps(doctor.getId(),day,LocalTime.of(8,30),LocalTime.of(9,30))); assertTrue(overlaps(doctor.getId(),day,LocalTime.of(8,0),LocalTime.of(18,0))); assertTrue(overlaps(doctor.getId(),day,LocalTime.of(10,0),LocalTime.of(11,0))); }
    @Test void adjacentIntervalsDoNotOverlap() { assertFalse(overlaps(doctor.getId(),day,LocalTime.of(12,0),LocalTime.of(13,0))); assertFalse(overlaps(doctor.getId(),day,LocalTime.of(8,0),LocalTime.of(9,0))); }
    @Test void ignoresOtherDoctorOrDate() { assertFalse(overlaps(other.getId(),day,LocalTime.of(9,0),LocalTime.of(10,0))); assertFalse(overlaps(doctor.getId(),day.plusDays(1),LocalTime.of(9,0),LocalTime.of(10,0))); assertTrue(schedules.findByDoctor_IdAndWorkDateOrderByStartTimeAsc(other.getId(),day).isEmpty()); }
    @Test void queryTimesMatchActualPostgresValues() { var s=schedules.findByDoctor_IdAndWorkDateOrderByStartTimeAsc(doctor.getId(),day).getFirst(); LocalTime time=jdbc.queryForObject("select start_time from doctor_schedules where id=?",(rs,n)->rs.getObject(1,LocalTime.class),s.getId()); assertEquals(LocalTime.of(9,0),time); assertTrue(contains(day,time,LocalTime.of(12,0))); }
    @Test void confirmsJvmZoneWhenRequested() { String expected=System.getProperty("test.expectedZone"); if(expected!=null) assertEquals(expected,ZoneId.systemDefault().getId()); }
}

package com.medicalcenter.entity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.jdbc.core.ConnectionCallback;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;

class DoctorScheduleTimezonePostgresTest extends AppointmentTestSupport {
    private final LocalDate day=LocalDate.of(2026,12,10);

    @Test void verifiesForkedJvmZone() {
        String expected=System.getProperty("test.expectedZone");
        if(expected!=null) assertEquals(expected, ZoneId.systemDefault().getId());
        System.out.println("TIMEZONE_JVM="+ZoneId.systemDefault());
    }
    @ParameterizedTest @ValueSource(strings={"00:00:00","08:00:00","09:00:00","12:30:45","18:00:00","23:59:59"})
    void hibernateWriteAndJdbcReadPreserveBothColumns(String input) {
        LocalTime time=LocalTime.parse(input);
        LocalTime begin=time.equals(LocalTime.of(23,59,59)) ? time.minusSeconds(1) : time;
        LocalTime finish=time.equals(LocalTime.of(23,59,59)) ? time : time.plusSeconds(1);
        var schedule=new DoctorSchedule(doctor,day,begin,finish); em.persist(schedule); em.flush();
        assertEquals(begin,schedule.getStartTime()); assertEquals(finish,schedule.getEndTime());
        Long id=schedule.getId();
        LocalTime[] raw=jdbc.queryForObject("select start_time,end_time from doctor_schedules where id=?",(rs,n)->new LocalTime[]{rs.getObject(1,LocalTime.class),rs.getObject(2,LocalTime.class)},id);
        assertArrayEquals(new LocalTime[]{begin,finish},raw);
        em.clear(); var saved=em.find(DoctorSchedule.class,id);
        assertEquals(begin,saved.getStartTime()); assertEquals(finish,saved.getEndTime()); assertEquals(day,saved.getWorkDate());
        System.out.printf("ZONE_RESULT=%s input=%s dbStart=%s dbEnd=%s date=%s%n",ZoneId.systemDefault(),time,raw[0],raw[1],saved.getWorkDate());
    }
    @Test void jdbcWriteIsReadUnchangedByHibernate() {
        Long id=jdbc.execute((ConnectionCallback<Long>) c->{
            try(var ps=c.prepareStatement("insert into doctor_schedules(doctor_id,work_date,start_time,end_time) values (?,?,?,?) returning id")) {
                ps.setLong(1,doctor.getId()); ps.setObject(2,day); ps.setObject(3,LocalTime.of(9,0)); ps.setObject(4,LocalTime.of(12,30,45));
                try(var rs=ps.executeQuery()){rs.next();return rs.getLong(1);}
            }
        });
        em.clear(); var saved=em.find(DoctorSchedule.class,id);
        assertEquals(LocalTime.of(9,0),saved.getStartTime()); assertEquals(LocalTime.of(12,30,45),saved.getEndTime()); assertEquals(day,saved.getWorkDate());
    }
    @Test void updatesThroughHibernate() {
        var s=new DoctorSchedule(doctor,day,LocalTime.of(8,0),LocalTime.of(9,0)); em.persist(s); em.flush();
        s.setStartTime(LocalTime.of(12,30,45)); s.setEndTime(LocalTime.of(18,0)); em.flush(); Long id=s.getId();
        assertEquals(LocalTime.of(12,30,45),jdbc.queryForObject("select start_time from doctor_schedules where id=?",(rs,n)->rs.getObject(1,LocalTime.class),id));
        em.clear(); assertEquals(LocalTime.of(18,0),em.find(DoctorSchedule.class,id).getEndTime()); assertEquals(day,em.find(DoctorSchedule.class,id).getWorkDate());
    }
    @Test void adjacentIntervalsAreAllowed() {
        em.persist(new DoctorSchedule(doctor,day,LocalTime.of(8,0),LocalTime.of(9,0)));
        em.persist(new DoctorSchedule(doctor,day,LocalTime.of(9,0),LocalTime.of(18,0))); em.flush();
        assertEquals(2,jdbc.queryForObject("select count(*) from doctor_schedules where doctor_id=?",Integer.class,doctor.getId()));
    }
    @Test void overlappingIntervalsAreRejected() {
        em.persist(new DoctorSchedule(doctor,day,LocalTime.of(8,0),LocalTime.of(12,0))); em.flush();
        dbError("23P01","excl_doctor_schedules_overlap",()->jdbc.update("insert into doctor_schedules(doctor_id,work_date,start_time,end_time) values (?,?,?,?)",doctor.getId(),day,LocalTime.of(9,0),LocalTime.of(13,0)));
    }
    @Test void sameIntervalsOnDifferentCalendarDatesAreAllowed() {
        em.persist(new DoctorSchedule(doctor,day,LocalTime.of(8,0),LocalTime.of(9,0)));
        em.persist(new DoctorSchedule(doctor,day.plusDays(1),LocalTime.of(8,0),LocalTime.of(9,0))); em.flush();
        assertEquals(2,jdbc.queryForObject("select count(distinct work_date) from doctor_schedules where doctor_id=?",Integer.class,doctor.getId()));
    }
}

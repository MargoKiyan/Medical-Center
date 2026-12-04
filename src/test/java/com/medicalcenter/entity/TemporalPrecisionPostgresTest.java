package com.medicalcenter.entity;

import org.junit.jupiter.api.Test;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.jdbc.core.ConnectionCallback;
import java.math.BigDecimal;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;

class TemporalPrecisionPostgresTest extends AppointmentTestSupport {
    @ParameterizedTest
    @ValueSource(strings = {"09:00:00", "09:00:00.000000001", "09:00:00.499999999", "09:00:00.500000000", "09:00:00.999999999", "23:59:59.999999999"})
    void scheduleTimeRoundTrip(String input) {
        LocalTime value=LocalTime.parse(input);
        String sql=jdbc.queryForObject("select cast(? as time(0))::text",String.class,input);
        String direct=jdbc.execute((ConnectionCallback<String>) connection -> {
            try (var ps=connection.prepareStatement("select cast(? as time(0))::text")) {
                ps.setObject(1,value); try (var rs=ps.executeQuery()) { rs.next(); return rs.getString(1); }
            }
        });
        LocalTime begin=value.getHour()==23 ? LocalTime.of(23,0) : LocalTime.of(8,0);
        var schedule=new DoctorSchedule(doctor,LocalDate.of(2026,12,10),begin,value);
        if (value.getNano() != 0) {
            var ex=assertThrows(ConstraintViolationException.class, () -> { em.persist(schedule); em.flush(); });
            assertTrue(ex.getConstraintViolations().stream().anyMatch(v -> v.getPropertyPath().toString().equals("endTime")));
            String expectedCast = switch (input) {
                case "09:00:00.000000001" -> "09:00:00";
                case "09:00:00.499999999", "09:00:00.500000000", "09:00:00.999999999" -> "09:00:01";
                case "23:59:59.999999999" -> "24:00:00";
                default -> throw new AssertionError(input);
            };
            assertEquals(expectedCast,sql); assertEquals(expectedCast,direct);
            return;
        }
        em.persist(schedule); em.flush(); LocalTime postFlush=schedule.getEndTime(); Long id=schedule.getId();
        String stored=jdbc.queryForObject("select end_time::text from doctor_schedules where id=?",String.class,id);
        em.clear(); LocalTime loaded=em.find(DoctorSchedule.class,id).getEndTime();
        assertEquals(value,postFlush);
        String expected = switch (input) {
            case "09:00:00", "09:00:00.000000001" -> "09:00:00";
            case "09:00:00.499999999", "09:00:00.500000000", "09:00:00.999999999" -> "09:00:01";
            default -> throw new AssertionError(input);
        };
        assertEquals(expected,stored); assertEquals(LocalTime.parse(expected),loaded);
        assertEquals(expected,sql); assertEquals(expected,direct);
    }
    @ParameterizedTest
    @ValueSource(strings = {"2026-12-10T09:00:00.123456Z", "2026-12-10T09:00:00.123456001Z", "2026-12-10T09:00:00.123456499Z", "2026-12-10T09:00:00.123456500Z", "2026-12-10T09:00:00.999999999Z"})
    void appointmentInstantRoundTrip(String input) {
        Instant value=Instant.parse(input);
        String sql=jdbc.queryForObject("select cast(? as timestamptz) at time zone 'UTC'",(rs,n)->rs.getObject(1,LocalDateTime.class).toInstant(ZoneOffset.UTC).toString(),input);
        String direct=jdbc.execute((ConnectionCallback<String>) connection -> {
            try (var ps=connection.prepareStatement("select cast(? as timestamptz) at time zone 'UTC'")) {
                ps.setObject(1,value.atOffset(ZoneOffset.UTC)); try(var rs=ps.executeQuery()) { rs.next(); return rs.getObject(1,LocalDateTime.class).toInstant(ZoneOffset.UTC).toString(); }
            }
        });
        if (value.getNano() % 1000 != 0) {
            Appointment invalid=new Appointment(patient,offer,user,value,value.plusSeconds(1800),new BigDecimal("125.50"));
            var ex=assertThrows(ConstraintViolationException.class, () -> { em.persist(invalid); em.flush(); });
            assertTrue(ex.getConstraintViolations().stream().anyMatch(v -> v.getPropertyPath().toString().equals("startAt")));
            String expectedDirect = input.endsWith("123456500Z") ? "2026-12-10T09:00:00.123457Z"
                : input.endsWith("999999999Z") ? "2026-12-10T09:00:01Z" : "2026-12-10T09:00:00.123456Z";
            assertEquals(expectedDirect,direct);
            String expectedSql = input.endsWith("999999999Z") ? "2026-12-10T09:00:01Z" : "2026-12-10T09:00:00.123456Z";
            assertEquals(expectedSql,sql);
            return;
        }
        Appointment a=new Appointment(patient,offer,user,value,value.plusSeconds(1800),new BigDecimal("125.50"));
        em.persist(a); em.flush(); Instant postFlush=a.getStartAt(); Long id=a.getId();
        Instant stored=jdbc.queryForObject("select start_at from appointments where id=?",(rs,n)->rs.getObject(1,OffsetDateTime.class).toInstant(),id);
        em.clear(); Instant loaded=em.find(Appointment.class,id).getStartAt();
        assertEquals(value,postFlush); assertEquals(stored,loaded);
        String expected = switch (input) {
            case "2026-12-10T09:00:00.123456Z", "2026-12-10T09:00:00.123456001Z", "2026-12-10T09:00:00.123456499Z" -> "2026-12-10T09:00:00.123456Z";
            case "2026-12-10T09:00:00.123456500Z" -> "2026-12-10T09:00:00.123457Z";
            case "2026-12-10T09:00:00.999999999Z" -> "2026-12-10T09:00:01Z";
            default -> throw new AssertionError(input);
        };
        assertEquals(Instant.parse(expected),stored);
        assertEquals(expected,direct);
        if (input.endsWith("123456500Z")) assertEquals("2026-12-10T09:00:00.123456Z",sql);
        System.out.printf("PRECISION|INSTANT|%s|flush=%s|db=%s|read=%s|SQL=%s|JDBC=%s%n",input,postFlush,stored,loaded,sql,direct);
    }
    @Test void lifecycleTimestampsRoundTrip() throws InterruptedException {
        Appointment a=createAppointment(); MedicalRecord r=new MedicalRecord(a,"Synthetic"); em.persist(r); em.flush();
        Long aId=a.getId(),rId=r.getId(),uId=user.getId(),pId=patient.getId();
        Instant ac=a.getCreatedAt(),au=a.getUpdatedAt(),rc=r.getCreatedAt(),ru=r.getUpdatedAt(),uc=user.getCreatedAt(),pc=patient.getCreatedAt();
        assertEquals(ac,au); assertEquals(rc,ru);
        Thread.sleep(5); a.setNotes("updated"); r.setNotes("updated"); em.flush(); Instant au2=a.getUpdatedAt(),ru2=r.getUpdatedAt();
        assertTrue(au2.compareTo(au)>=0); assertTrue(ru2.compareTo(ru)>=0);
        Instant[] db=jdbc.queryForObject("select a.created_at,a.updated_at,r.created_at,r.updated_at,u.created_at,p.created_at from appointments a join medical_records r on r.appointment_id=a.id join users u on u.id=a.created_by join patients p on p.id=a.patient_id where a.id=?",(rs,n)->{Instant[] x=new Instant[6]; for(int i=0;i<6;i++) x[i]=rs.getObject(i+1,OffsetDateTime.class).toInstant(); return x;},aId);
        em.clear(); var ar=em.find(Appointment.class,aId); var rr=em.find(MedicalRecord.class,rId);
        assertArrayEquals(new Instant[]{ac,au2,rc,ru2,uc,pc},db);
        assertEquals(ac,ar.getCreatedAt()); assertEquals(au2,ar.getUpdatedAt()); assertEquals(rc,rr.getCreatedAt()); assertEquals(ru2,rr.getUpdatedAt());
        assertEquals(uc,em.find(User.class,uId).getCreatedAt()); assertEquals(pc,em.find(Patient.class,pId).getCreatedAt());
        System.out.printf("PRECISION|CALLBACKS|appointment=%s,%s->%s|record=%s,%s->%s|user=%s|patient=%s|db=read=flush%n",ac,au,au2,rc,ru,ru2,uc,pc);
    }
    private static String sqlState(Throwable t) {
        for(Throwable c=t;c!=null;c=c.getCause()) if(c instanceof java.sql.SQLException sql) return sql.getSQLState();
        return null;
    }
}

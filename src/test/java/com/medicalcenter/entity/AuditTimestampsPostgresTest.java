package com.medicalcenter.entity;

import jakarta.persistence.Column;
import org.junit.jupiter.api.Test;
import java.lang.reflect.Modifier;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.OffsetDateTime;
import static org.junit.jupiter.api.Assertions.*;

class AuditTimestampsPostgresTest extends AppointmentTestSupport {
    private static void microseconds(Instant value) { assertNotNull(value); assertEquals(0,value.getNano()%1000); }
    private Instant databaseTime(String table,String column,Long id) {
        return jdbc.queryForObject("select "+column+" from "+table+" where id=?",(rs,n)->rs.getObject(1,OffsetDateTime.class).toInstant(),id);
    }
    @Test void userAndPatientCreatedAtPersistAtMicrosecondPrecision() {
        Long userId=user.getId(),patientId=patient.getId(); Instant u=user.getCreatedAt(),p=patient.getCreatedAt();
        microseconds(u); microseconds(p); assertEquals(u,databaseTime("users","created_at",userId));
        assertEquals(p,databaseTime("patients","created_at",patientId)); em.clear();
        assertEquals(u,em.find(User.class,userId).getCreatedAt()); assertEquals(p,em.find(Patient.class,patientId).getCreatedAt());
    }
    @Test void userAndPatientUpdatesKeepCreatedAtUnchanged() {
        Long userId=user.getId(), patientId=patient.getId();
        Instant userCreated=user.getCreatedAt(), patientCreated=patient.getCreatedAt();
        user.setActive(false); patient.setActive(false); em.flush();
        assertEquals(userCreated,databaseTime("users","created_at",userId));
        assertEquals(patientCreated,databaseTime("patients","created_at",patientId));
        em.clear();
        assertEquals(userCreated,em.find(User.class,userId).getCreatedAt());
        assertEquals(patientCreated,em.find(Patient.class,patientId).getCreatedAt());
    }
    @Test void appointmentAndRecordCreationUseSameInstant() {
        var a=createAppointment(); var r=new MedicalRecord(a,"Synthetic"); em.persist(r); em.flush();
        Long aId=a.getId(),rId=r.getId(); Instant ac=a.getCreatedAt(),rc=r.getCreatedAt();
        microseconds(ac); microseconds(rc); assertEquals(ac,a.getUpdatedAt()); assertEquals(rc,r.getUpdatedAt());
        assertEquals(ac,databaseTime("appointments","created_at",aId)); assertEquals(ac,databaseTime("appointments","updated_at",aId));
        assertEquals(rc,databaseTime("medical_records","created_at",rId)); assertEquals(rc,databaseTime("medical_records","updated_at",rId));
        em.clear(); assertEquals(ac,em.find(Appointment.class,aId).getCreatedAt()); assertEquals(rc,em.find(MedicalRecord.class,rId).getUpdatedAt());
    }
    @Test void creationTimestampsAreNotPubliclySettableAndAreNotUpdatable() throws Exception {
        for (Class<?> type:new Class<?>[]{User.class,Patient.class,Appointment.class,MedicalRecord.class}) {
            var field=type.getDeclaredField("createdAt"); assertFalse(field.getAnnotation(Column.class).updatable());
            assertTrue(java.util.Arrays.stream(type.getMethods()).noneMatch(m->m.getName().equals("setCreatedAt") && Modifier.isPublic(m.getModifiers())));
        }
        for (Class<?> type:new Class<?>[]{Appointment.class,MedicalRecord.class})
            assertTrue(java.util.Arrays.stream(type.getMethods()).noneMatch(m->m.getName().equals("setUpdatedAt") && Modifier.isPublic(m.getModifiers())));
    }
    @Test void sequentialUpdatesPreserveCreationAndDoNotDecreaseUpdateTimes() {
        var a=createAppointment(); var r=new MedicalRecord(a,"Synthetic"); em.persist(r); em.flush();
        Long aid=a.getId(),rid=r.getId(); Instant ac=a.getCreatedAt(),rc=r.getCreatedAt(),au=a.getUpdatedAt(),ru=r.getUpdatedAt();
        for(int i=0;i<3;i++) {
            a.setNotes("appointment "+i); r.setNotes("record "+i); em.flush();
            assertFalse(a.getUpdatedAt().isBefore(au)); assertFalse(r.getUpdatedAt().isBefore(ru));
            au=a.getUpdatedAt(); ru=r.getUpdatedAt(); microseconds(au); microseconds(ru);
        }
        assertEquals(ac,databaseTime("appointments","created_at",aid)); assertEquals(au,databaseTime("appointments","updated_at",aid));
        assertEquals(rc,databaseTime("medical_records","created_at",rid)); assertEquals(ru,databaseTime("medical_records","updated_at",rid));
        em.clear(); assertEquals(ac,em.find(Appointment.class,aid).getCreatedAt()); assertEquals(au,em.find(Appointment.class,aid).getUpdatedAt());
        assertEquals(rc,em.find(MedicalRecord.class,rid).getCreatedAt()); assertEquals(ru,em.find(MedicalRecord.class,rid).getUpdatedAt());
    }
    @Test void futurePreviousAppointmentTimestampSurvivesEarlierClock() {
        var a=createAppointment(); Long id=a.getId(); Instant created=a.getCreatedAt(), future=Instant.parse("2099-01-01T00:00:00.123456Z");
        jdbc.update("update appointments set updated_at=? where id=?",Timestamp.from(future),id); em.clear();
        var loaded=em.find(Appointment.class,id); assertEquals(future,loaded.getUpdatedAt()); loaded.setNotes("updated"); em.flush();
        assertEquals(future,loaded.getUpdatedAt()); assertEquals(created,loaded.getCreatedAt()); assertEquals(future,databaseTime("appointments","updated_at",id));
        em.clear(); assertEquals(future,em.find(Appointment.class,id).getUpdatedAt());
    }
    @Test void futurePreviousMedicalRecordTimestampSurvivesEarlierClock() {
        var a=createAppointment(); var r=new MedicalRecord(a,"Synthetic"); em.persist(r); em.flush(); Long id=r.getId();
        Instant created=r.getCreatedAt(),future=Instant.parse("2099-01-01T00:00:00.654321Z");
        jdbc.update("update medical_records set updated_at=? where id=?",Timestamp.from(future),id); em.clear();
        var loaded=em.find(MedicalRecord.class,id); assertEquals(future,loaded.getUpdatedAt()); loaded.setNotes("updated"); em.flush();
        assertEquals(future,loaded.getUpdatedAt()); assertEquals(created,loaded.getCreatedAt()); assertEquals(future,databaseTime("medical_records","updated_at",id));
        em.clear(); assertEquals(future,em.find(MedicalRecord.class,id).getUpdatedAt());
    }
}

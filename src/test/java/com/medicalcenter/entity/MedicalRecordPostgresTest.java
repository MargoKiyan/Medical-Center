package com.medicalcenter.entity;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MedicalRecordPostgresTest extends AppointmentTestSupport {
    private MedicalRecord createRecord() { var r=new MedicalRecord(createAppointment(),"Examination"); em.persist(r); em.flush(); return r; }
    @Test void savesAndFindsRecord() { var r=createRecord(); Long id=r.getId(); em.clear(); assertNotNull(em.find(MedicalRecord.class,id)); }
    @Test void linksAppointment() { var r=createRecord(); Long id=r.getId(), appointmentId=r.getAppointment().getId(); em.clear(); assertEquals(appointmentId,em.find(MedicalRecord.class,id).getAppointment().getId()); }
    @Test void storesLongText() { var r=createRecord(); r.setExaminationResults("x".repeat(1000)); r.setComplaints("y".repeat(1000)); em.flush(); Long id=r.getId(); em.clear(); assertEquals(1000,em.find(MedicalRecord.class,id).getExaminationResults().length()); assertEquals(1000,em.find(MedicalRecord.class,id).getComplaints().length()); }
    @Test void allowsOptionalNullFields() { var r=createRecord(); Long id=r.getId(); em.clear(); var v=em.find(MedicalRecord.class,id); assertNull(v.getDiagnosis()); assertNull(v.getComplaints()); assertNull(v.getAnamnesis()); assertNull(v.getRecommendations()); assertNull(v.getNotes()); }
    @Test void rejectsSecondRecord() { var r=createRecord(); dbError("23505","uq_medical_records_appointment",()->jdbc.update("insert into medical_records(appointment_id,examination_results) values (?,?)",r.getAppointment().getId(),"Test")); }
    @Test void rejectsMissingAppointment() { dbError("23503","fk_medical_records_appointment",()->jdbc.update("insert into medical_records(appointment_id,examination_results) values (?,?)",Long.MAX_VALUE,"Test")); }
    @Test void rejectsNullExaminationResults() { var a=createAppointment(); dbError("23502",null,()->jdbc.update("insert into medical_records(appointment_id,examination_results) values (?,?)",a.getId(),null)); }
    @Test void maintainsTimestampsOnUpdate() throws InterruptedException { var r=createRecord(); var created=r.getCreatedAt(); var updated=r.getUpdatedAt(); assertNotNull(created); assertEquals(created,updated); Thread.sleep(5); r.setNotes("Updated"); em.flush(); Long id=r.getId(); em.clear(); var saved=em.find(MedicalRecord.class,id); assertEquals(created,saved.getCreatedAt()); assertTrue(saved.getUpdatedAt().isAfter(updated)); }
    @Test void rejectsDeletingReferencedAppointment() { var r=createRecord(); Long id=r.getAppointment().getId(); dbError("23503","fk_medical_records_appointment",()->jdbc.update("delete from appointments where id=?",id)); }
}

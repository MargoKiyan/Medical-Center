package com.medicalcenter.management;

import com.medicalcenter.entity.*;
import com.medicalcenter.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.*;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.MOCK,properties={"spring.datasource.hikari.maximum-pool-size=2","spring.datasource.hikari.minimum-idle=0"})
@ActiveProfiles("postgres")
class MedicalRecordRollbackPostgresTest extends MedicalRecordFixture {
    @DynamicPropertySource static void database(DynamicPropertyRegistry r){isolated(r);}
    @MockitoSpyBean MedicalRecordRepository recordSpy;
    @MockitoSpyBean AppointmentRepository appointmentSpy;
    @Test void recordInsertFailureLeavesBothTablesUnchanged(){auth();doThrow(new DataIntegrityViolationException("synthetic failure")).when(recordSpy).saveAndFlush(any(MedicalRecord.class));assertThrows(DataIntegrityViolationException.class,()->service.complete(appointmentId,input()));assertEquals("IN_PROGRESS",status());assertEquals(0,recordCount());}
    @Test void appointmentUpdateFailureRollsBackInsertedRecord(){auth();doThrow(new DataIntegrityViolationException("synthetic failure")).when(appointmentSpy).saveAndFlush(any(Appointment.class));assertThrows(DataIntegrityViolationException.class,()->service.complete(appointmentId,input()));assertEquals("IN_PROGRESS",status());assertEquals(0,recordCount());}
}

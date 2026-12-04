package com.medicalcenter.repository;

import com.medicalcenter.entity.*;
import com.medicalcenter.enums.AppointmentStatus;
import org.junit.jupiter.api.BeforeEach;
import java.math.BigDecimal;
import java.time.*;

abstract class AppointmentRepositoryFixtures extends DoctorRepositoryFixtures {
    Doctor d1,d2; MedicalService service; Patient p1,p2; User creator; DoctorService offer1,offer2; Appointment a1,a2,a3;
    final Instant start=Instant.parse("2030-01-02T09:00:00.123456Z");
    @BeforeEach void appointmentsFixture() {
        Specialty sp=specialty("Appt repository specialty"); d1=doctor("appt_repo_doc_a","A",sp,true); d2=doctor("appt_repo_doc_b","B",sp,true);
        creator=d1.getUser(); service=service("Appt repo service",true); offer1=offer(d1,service,true); offer2=offer(d2,service,true);
        p1=new Patient("AR-1","Alpha","Test",LocalDate.of(1990,1,1),"000"); p2=new Patient("AR-2","Beta","Test",LocalDate.of(1990,1,1),"000"); em.persist(p1); em.persist(p2);
        a1=appointment(p1,offer1,start,AppointmentStatus.SCHEDULED); a2=appointment(p1,offer1,start.plusSeconds(1800),AppointmentStatus.COMPLETED);
        a3=appointment(p2,offer2,start,AppointmentStatus.ARRIVED); flushAndClear();
    }
    Appointment appointment(Patient p,DoctorService ds,Instant time,AppointmentStatus status) {
        var a=new Appointment(p,ds,creator,time,time.plusSeconds(1800),new BigDecimal("125.50")); a.setStatus(status);
        if(status==AppointmentStatus.CANCELLED)a.setCancellationReason("Synthetic"); em.persist(a); return a;
    }
}

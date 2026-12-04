package com.medicalcenter.management;

import com.medicalcenter.enums.AppointmentStatus;
import com.medicalcenter.repository.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @PreAuthorize("@currentUserService.hasRole('ADMIN') or @currentUserService.hasRole('RECEPTIONIST')")
public class VisitHistoryService {
    public record Info(Long appointmentId,Instant startAt,String doctorName,String serviceName,AppointmentStatus status,BigDecimal priceAtBooking,boolean hasMedicalRecord) {}
    private final AppointmentRepository appointments;private final PatientRepository patients;private final ManagementSupport support;
    public VisitHistoryService(AppointmentRepository appointments,PatientRepository patients,ManagementSupport support){this.appointments=appointments;this.patients=patients;this.support=support;}
    @Transactional(readOnly=true) public Page<Info> list(Long patientId,int page,int size){if(!patients.existsById(patientId))throw ManagementException.missing();return appointments.visitHistory(patientId,support.page(page,size,"startAt",true,Set.of("startAt"))).map(r->new Info(r.getAppointmentId(),r.getStartAt(),r.getDoctorLastName()+" "+r.getDoctorFirstName(),r.getServiceName(),r.getStatus(),r.getPriceAtBooking(),r.getHasMedicalRecord()));}
}

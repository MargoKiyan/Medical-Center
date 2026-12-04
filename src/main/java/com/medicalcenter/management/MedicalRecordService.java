package com.medicalcenter.management;

import com.medicalcenter.entity.MedicalRecord;
import com.medicalcenter.enums.*;
import com.medicalcenter.repository.*;
import com.medicalcenter.security.CurrentUserService;
import jakarta.persistence.EntityManager;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @PreAuthorize("@currentUserService.hasRole('DOCTOR')")
public class MedicalRecordService {
    public record Complete(@Size(max=10000) String complaints,@Size(max=20000) String anamnesis,
                           @NotBlank @Size(max=20000) String examinationResults,@Size(max=10000) String diagnosis,
                           @Size(max=20000) String recommendations,@Size(max=10000) String notes) {
        @Override public String toString(){return "Complete[clinical text redacted]";}
    }
    public record Info(Long id,Long appointmentId,Long patientId,String patientName,String cardNumber,Instant appointmentStart,
                       String serviceName,String complaints,String anamnesis,String examinationResults,String diagnosis,String recommendations,String notes,Instant createdAt,Instant updatedAt) {
        @Override public String toString(){return "Info[clinical data redacted]";}
    }
    private final MedicalRecordRepository records;private final AppointmentRepository appointments;private final AppointmentService appointmentService;
    private final UserRepository users;private final CurrentUserService current;private final ManagementSupport support;private final EntityManager em;
    public MedicalRecordService(MedicalRecordRepository records,AppointmentRepository appointments,AppointmentService appointmentService,UserRepository users,CurrentUserService current,ManagementSupport support,EntityManager em){this.records=records;this.appointments=appointments;this.appointmentService=appointmentService;this.users=users;this.current=current;this.support=support;this.em=em;}
    private Long doctorId(){var u=current.requireCurrent();if(u.role()!=UserRole.DOCTOR||u.doctorId()==null)throw new AccessDeniedException("Доступ заборонено");return u.doctorId();}
    private Info info(MedicalRecord m){var a=m.getAppointment();var p=a.getPatient();return new Info(m.getId(),a.getId(),p.getId(),p.getLastName()+" "+p.getFirstName(),p.getCardNumber(),a.getStartAt(),a.getDoctorService().getMedicalService().getName(),m.getComplaints(),m.getAnamnesis(),m.getExaminationResults(),m.getDiagnosis(),m.getRecommendations(),m.getNotes(),m.getCreatedAt(),m.getUpdatedAt());}
    @Transactional(rollbackFor=Exception.class) public Info complete(Long appointmentId,Complete input){
        support.validate(input);var initial=current.requireCurrent();Long doctor=doctorId();
        if(!appointments.existsByIdAndDoctorService_Doctor_Id(appointmentId,doctor))throw ManagementException.missing();
        var account=users.lockById(initial.id()).orElseThrow(()->new AccessDeniedException("Доступ заборонено"));em.refresh(account);
        if(!Boolean.TRUE.equals(account.getActive())||account.getRole().getName()!=UserRole.DOCTOR)throw new AccessDeniedException("Доступ заборонено");
        var a=appointmentService.lockedAppointment(appointmentId);var refreshed=current.requireCurrent();
        if(refreshed.role()!=UserRole.DOCTOR||!Objects.equals(refreshed.doctorId(),doctor)||!Objects.equals(a.getDoctorService().getDoctor().getId(),doctor))throw ManagementException.missing();
        if(!Boolean.TRUE.equals(a.getDoctorService().getDoctor().getActive()))throw new AccessDeniedException("Доступ заборонено");
        if(a.getStatus()!=AppointmentStatus.IN_PROGRESS||records.existsByAppointment_Id(appointmentId))throw ManagementException.conflict("Консультацію неможливо завершити");
        var m=new MedicalRecord(a,input.examinationResults());m.setComplaints(input.complaints());m.setAnamnesis(input.anamnesis());m.setDiagnosis(input.diagnosis());m.setRecommendations(input.recommendations());m.setNotes(input.notes());
        try {records.saveAndFlush(m);a.setStatus(AppointmentStatus.COMPLETED);appointments.saveAndFlush(a);return info(m);}
        catch(DataIntegrityViolationException ex){for(Throwable t=ex;t!=null;t=t.getCause())if(t instanceof org.hibernate.exception.ConstraintViolationException c && ("23505".equals(c.getSQLState())||"23503".equals(c.getSQLState())))throw ManagementException.conflict("Консультацію неможливо завершити");throw ex;}
    }
    @Transactional(readOnly=true) public Info get(Long id){return info(records.findByIdAndAppointment_DoctorService_Doctor_Id(id,doctorId()).orElseThrow(ManagementException::missing));}
    @Transactional(readOnly=true) public Info byAppointment(Long id){return info(records.findByAppointment_IdAndAppointment_DoctorService_Doctor_Id(id,doctorId()).orElseThrow(ManagementException::missing));}
    @Transactional(readOnly=true) public Page<Info> search(Long patientId,Instant from,Instant to,int page,int size){
        Long doctor=doctorId();if(from!=null&&to!=null&&!from.isBefore(to))throw new IllegalArgumentException("Некоректний період");
        return records.findAll((root,q,cb)->{var a=root.get("appointment");var terms=new ArrayList<jakarta.persistence.criteria.Predicate>();terms.add(cb.equal(a.get("doctorService").get("doctor").get("id"),doctor));if(patientId!=null)terms.add(cb.equal(a.get("patient").get("id"),patientId));if(from!=null)terms.add(cb.greaterThanOrEqualTo(a.get("startAt"),from));if(to!=null)terms.add(cb.lessThan(a.get("startAt"),to));return cb.and(terms.toArray(jakarta.persistence.criteria.Predicate[]::new));},support.page(page,size,"id",true,Set.of("id"))).map(this::info);
    }
}

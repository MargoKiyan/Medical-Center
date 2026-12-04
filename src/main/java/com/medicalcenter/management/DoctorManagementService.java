package com.medicalcenter.management;

import com.medicalcenter.entity.Doctor;
import com.medicalcenter.enums.*;
import com.medicalcenter.repository.*;
import com.medicalcenter.security.CurrentUserService;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@PreAuthorize("@currentUserService.hasRole('ADMIN') or @currentUserService.hasRole('RECEPTIONIST')")
public class DoctorManagementService {
    public record Create(@NotNull Long userId,@NotNull Long specialtyId,@NotBlank @Size(max=100) String lastName,@NotBlank @Size(max=100) String firstName,@Size(max=100) String middleName,@Size(max=20) String phone,@Email @Size(max=254) String email,@NotNull LocalDate hireDate,String qualification) { }
    public record Edit(@NotNull Long specialtyId,@NotBlank @Size(max=100) String lastName,@NotBlank @Size(max=100) String firstName,@Size(max=100) String middleName,@Size(max=20) String phone,@Email @Size(max=254) String email,@NotNull LocalDate hireDate,String qualification) { }
    public record Info(Long id,Long userId,String username,Long specialtyId,String specialty,String lastName,String firstName,String middleName,String phone,String email,LocalDate hireDate,String qualification,boolean active,boolean futureAppointments) { }
    private final DoctorRepository repo; private final UserRepository users; private final SpecialtyRepository specialties;
    private final AppointmentRepository appointments; private final CurrentUserService current; private final ManagementSupport support;
    public DoctorManagementService(DoctorRepository repo,UserRepository users,SpecialtyRepository specialties,AppointmentRepository appointments,CurrentUserService current,ManagementSupport support) {this.repo=repo;this.users=users;this.specialties=specialties;this.appointments=appointments;this.current=current;this.support=support;}
    private boolean future(Long id) { return appointments.existsByDoctorService_Doctor_IdAndStartAtAfterAndStatusIn(id,Instant.now(),List.of(AppointmentStatus.SCHEDULED,AppointmentStatus.ARRIVED,AppointmentStatus.IN_PROGRESS)); }
    private Info info(Doctor d,boolean admin) { return new Info(d.getId(),admin?d.getUser().getId():null,admin?d.getUser().getUsername():null,d.getSpecialty().getId(),d.getSpecialty().getName(),d.getLastName(),d.getFirstName(),d.getMiddleName(),d.getPhone(),d.getEmail(),d.getHireDate(),d.getQualification(),d.getActive(),admin && future(d.getId())); }
    @Transactional(readOnly=true) public Page<Info> search(String lastName,Long specialtyId,Boolean active,int page,int size,String sort,boolean desc) {
        boolean admin=current.hasRole("ADMIN"); Boolean filter=admin?active:Boolean.TRUE;
        return repo.findAll((root,q,cb)->{
            var terms=new ArrayList<jakarta.persistence.criteria.Predicate>();
            if(lastName!=null&&!lastName.isBlank()) terms.add(cb.like(cb.lower(root.get("lastName")),ManagementSupport.like(lastName),'\\'));
            if(specialtyId!=null) terms.add(cb.equal(root.get("specialty").get("id"),specialtyId));
            if(filter!=null) terms.add(cb.equal(root.get("active"),filter));
            if(!admin) terms.add(cb.isTrue(root.get("user").get("active")));
            return cb.and(terms.toArray(jakarta.persistence.criteria.Predicate[]::new));
        },support.page(page,size,sort,desc,Set.of("id","lastName","firstName","hireDate","active"))).map(d->info(d,admin));
    }
    @Transactional(readOnly=true) public Info get(Long id) {
        boolean admin=current.hasRole("ADMIN"); Doctor d=repo.findById(id).orElseThrow(ManagementException::missing);
        if(!admin && (!d.getActive() || !d.getUser().getActive())) throw ManagementException.missing(); return info(d,admin);
    }
    @PreAuthorize("@currentUserService.hasRole('ADMIN')") @Transactional public Info create(Create i) {
        support.validate(i); var user=users.lockById(i.userId()).orElseThrow(ManagementException::missing);
        if(!user.getActive()||user.getRole().getName()!=UserRole.DOCTOR) throw ManagementException.conflict("Потрібний активний користувач із роллю лікаря");
        if(repo.existsByUser_Id(user.getId())) throw ManagementException.conflict("Профіль для користувача вже існує");
        var d=new Doctor(user,specialties.findById(i.specialtyId()).orElseThrow(ManagementException::missing),i.lastName(),i.firstName(),i.hireDate());
        d.setMiddleName(i.middleName());d.setPhone(i.phone());d.setEmail(i.email());d.setQualification(i.qualification());
        try{return info(repo.saveAndFlush(d),true);}catch(DataIntegrityViolationException ex){throw ManagementSupport.conflict(ex);}
    }
    @PreAuthorize("@currentUserService.hasRole('ADMIN')") @Transactional public Info update(Long id,Edit i) {
        support.validate(i);var d=repo.lockById(id).orElseThrow(ManagementException::missing);
        d.setSpecialty(specialties.findById(i.specialtyId()).orElseThrow(ManagementException::missing)); d.setLastName(i.lastName());d.setFirstName(i.firstName());d.setMiddleName(i.middleName());d.setPhone(i.phone());d.setEmail(i.email());d.setHireDate(i.hireDate());d.setQualification(i.qualification());
        try{return info(repo.saveAndFlush(d),true);}catch(DataIntegrityViolationException ex){throw ManagementSupport.conflict(ex);}
    }
    @PreAuthorize("@currentUserService.hasRole('ADMIN')") @Transactional public Info setActive(Long id,boolean active) { var d=repo.lockById(id).orElseThrow(ManagementException::missing); d.setActive(active); repo.flush(); return info(d,true); }
}

package com.medicalcenter.management;

import com.medicalcenter.entity.MedicalService;
import com.medicalcenter.repository.MedicalServiceRepository;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.Set;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@PreAuthorize("@currentUserService.hasRole('ADMIN') or @currentUserService.hasRole('RECEPTIONIST')")
public class MedicalServiceManagementService {
    public record Input(@NotBlank @Size(max=150) String name,String description,@NotNull @DecimalMin("0.00") @Digits(integer=8,fraction=2) BigDecimal price,@NotNull @Positive Integer durationMinutes) { }
    public record Info(Long id,String name,String description,BigDecimal price,int durationMinutes,boolean active) { }
    private final MedicalServiceRepository repo; private final ManagementSupport support; private final com.medicalcenter.security.CurrentUserService current;
    public MedicalServiceManagementService(MedicalServiceRepository repo,ManagementSupport support,com.medicalcenter.security.CurrentUserService current) { this.repo=repo;this.support=support;this.current=current; }
    private Info info(MedicalService s) { return new Info(s.getId(),s.getName(),s.getDescription(),s.getPrice(),s.getDurationMinutes(),s.getActive()); }
    @Transactional(readOnly=true) public Page<Info> search(String name,Boolean active,int page,int size,String sort,boolean desc) {
        if(current.hasRole("RECEPTIONIST")) active=true;
        Boolean filter=active;
        return repo.findAll((root,q,cb)-> {
            var terms=new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
            if(name!=null&&!name.isBlank()) terms.add(cb.like(cb.lower(root.get("name")),ManagementSupport.like(name),'\\'));
            if(filter!=null) terms.add(cb.equal(root.get("active"),filter));
            return cb.and(terms.toArray(jakarta.persistence.criteria.Predicate[]::new));
        },support.page(page,size,sort,desc,Set.of("id","name","price","durationMinutes","active"))).map(this::info);
    }
    private void copy(MedicalService s,Input i) { s.setName(i.name());s.setDescription(i.description());s.setPrice(i.price());s.setDurationMinutes(i.durationMinutes()); }
    private Info save(MedicalService s) { try{return info(repo.saveAndFlush(s));}catch(DataIntegrityViolationException ex){throw ManagementSupport.conflict(ex);} }
    @PreAuthorize("@currentUserService.hasRole('ADMIN')") @Transactional public Info create(Input i) { support.validate(i); var s=new MedicalService(i.name(),i.price(),i.durationMinutes());copy(s,i);return save(s); }
    @PreAuthorize("@currentUserService.hasRole('ADMIN')") @Transactional public Info update(Long id,Input i) { support.validate(i);var s=repo.lockById(id).orElseThrow(ManagementException::missing);copy(s,i);return save(s); }
    @PreAuthorize("@currentUserService.hasRole('ADMIN')") @Transactional public Info setActive(Long id,boolean active) {var s=repo.lockById(id).orElseThrow(ManagementException::missing);s.setActive(active);return save(s);}
}

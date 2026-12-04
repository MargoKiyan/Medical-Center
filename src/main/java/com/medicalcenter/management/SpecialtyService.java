package com.medicalcenter.management;

import com.medicalcenter.entity.Specialty;
import com.medicalcenter.repository.SpecialtyRepository;
import jakarta.validation.constraints.*;
import java.util.Set;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@PreAuthorize("@currentUserService.hasRole('ADMIN') or @currentUserService.hasRole('RECEPTIONIST')")
public class SpecialtyService {
    public record Input(@NotBlank @Size(max=100) String name,String description) { }
    public record Info(Long id,String name,String description) { }
    private final SpecialtyRepository repo; private final ManagementSupport support;
    public SpecialtyService(SpecialtyRepository repo,ManagementSupport support) { this.repo=repo; this.support=support; }
    private Info info(Specialty s) { return new Info(s.getId(),s.getName(),s.getDescription()); }
    @Transactional(readOnly=true) public Page<Info> search(String name,int page,int size,String sort,boolean desc) {
        return repo.findAll((root,q,cb)->name==null||name.isBlank()?cb.conjunction():cb.like(cb.lower(root.get("name")),ManagementSupport.like(name),'\\'),
                support.page(page,size,sort,desc,Set.of("id","name"))).map(this::info);
    }
    @PreAuthorize("@currentUserService.hasRole('ADMIN')") @Transactional public Info create(Input input) {
        support.validate(input); var entity=new Specialty(input.name()); entity.setDescription(input.description());
        try { return info(repo.saveAndFlush(entity)); } catch(DataIntegrityViolationException ex) { throw ManagementSupport.conflict(ex); }
    }
    @PreAuthorize("@currentUserService.hasRole('ADMIN')") @Transactional public Info update(Long id,Input input) {
        support.validate(input); var entity=repo.findById(id).orElseThrow(ManagementException::missing);
        entity.setName(input.name()); entity.setDescription(input.description());
        try { return info(repo.saveAndFlush(entity)); } catch(DataIntegrityViolationException ex) { throw ManagementSupport.conflict(ex); }
    }
}

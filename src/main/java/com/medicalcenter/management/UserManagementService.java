package com.medicalcenter.management;

import com.medicalcenter.entity.User;
import com.medicalcenter.enums.UserRole;
import com.medicalcenter.repository.*;
import com.medicalcenter.security.*;
import jakarta.validation.constraints.*;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@PreAuthorize("@currentUserService.hasRole('ADMIN')")
public class UserManagementService {
    public record CreateUser(@NotBlank String username,@NotNull String password,@NotNull UserRole role) {
        @Override public String toString() { return "CreateUser[credentials redacted]"; }
    }
    public record UserInfo(Long id,String username,UserRole role,boolean active) { }
    private final UserRepository users; private final RoleRepository roles; private final DoctorRepository doctors;
    private final UsernameNormalizer normalizer; private final PasswordEncoder encoder; private final CurrentUserService current; private final ManagementSupport support;
    public UserManagementService(UserRepository users,RoleRepository roles,DoctorRepository doctors,UsernameNormalizer normalizer,PasswordEncoder encoder,CurrentUserService current,ManagementSupport support) {
        this.users=users;this.roles=roles;this.doctors=doctors;this.normalizer=normalizer;this.encoder=encoder;this.current=current;this.support=support;
    }
    private UserInfo info(User u) { return new UserInfo(u.getId(),u.getUsername(),u.getRole().getName(),u.getActive()); }
    @Transactional(readOnly=true) public Page<UserInfo> search(String username,UserRole role,Boolean active,int page,int size,String sort,boolean desc) {
        var pageable=support.page(page,size,sort,desc,Set.of("id","username","active","createdAt"));
        return users.findAll((root,q,cb)-> {
            var terms=new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
            if(username!=null && !username.isBlank()) terms.add(cb.like(root.get("username"),ManagementSupport.like(username),'\\'));
            if(role!=null) terms.add(cb.equal(root.get("role").get("name"),role));
            if(active!=null) terms.add(cb.equal(root.get("active"),active));
            return cb.and(terms.toArray(jakarta.persistence.criteria.Predicate[]::new));
        },pageable).map(this::info);
    }
    @Transactional(readOnly=true) public Page<UserInfo> eligibleDoctors(String name,int page,int size) {
        return users.findAll((root,q,cb)-> {
            var sub=q.subquery(Long.class); var doctor=sub.from(com.medicalcenter.entity.Doctor.class);
            sub.select(doctor.get("id")).where(cb.equal(doctor.get("user").get("id"),root.get("id")));
            var condition=cb.and(cb.isTrue(root.get("active")),cb.equal(root.get("role").get("name"),UserRole.DOCTOR),cb.not(cb.exists(sub)));
            return name==null || name.isBlank()?condition:cb.and(condition,cb.like(root.get("username"),ManagementSupport.like(name),'\\'));
        },support.page(page,size,"username",false,Set.of("username"))).map(this::info);
    }
    @Transactional public UserInfo create(CreateUser input) {
        support.validate(input); String login=normalizer.normalize(input.username());
        if(!login.matches("[a-z0-9._-]{3,50}")) throw new IllegalArgumentException("Неприпустимий логін");
        String password=input.password(); if(password.codePointCount(0,password.length())<15 || password.getBytes(StandardCharsets.UTF_8).length>72)
            throw new IllegalArgumentException("Пароль має містити щонайменше 15 символів і не більше 72 байтів UTF-8");
        roles.lockByName(UserRole.ADMIN).orElseThrow(ManagementException::missing);
        var role=roles.findByName(input.role()).orElseThrow(ManagementException::missing);
        try { return info(users.saveAndFlush(new User(login,encoder.encode(password),role))); }
        catch(DataIntegrityViolationException ex) { throw ManagementSupport.conflict(ex); }
    }
    @Transactional public UserInfo setActive(Long id,boolean active) {
        roles.lockByName(UserRole.ADMIN).orElseThrow(ManagementException::missing);
        var u=users.lockById(id).orElseThrow(ManagementException::missing);
        if(!active && u.getActive()) {
            if(current.requireCurrent().id().equals(id)) throw ManagementException.conflict("Неможливо деактивувати власний обліковий запис");
            if(u.getRole().getName()==UserRole.ADMIN && users.countByRole_NameAndActiveTrue(UserRole.ADMIN)<=1) throw ManagementException.conflict("Потрібен активний адміністратор");
        }
        u.setActive(active); users.flush(); return info(u);
    }
    @Transactional public UserInfo changeRole(Long id,UserRole role) {
        if(role==null) throw new IllegalArgumentException("Оберіть роль");
        roles.lockByName(UserRole.ADMIN).orElseThrow(ManagementException::missing);
        var u=users.lockById(id).orElseThrow(ManagementException::missing);
        if(u.getRole().getName()!=role) {
            if(current.requireCurrent().id().equals(id)) throw ManagementException.conflict("Неможливо змінити власну роль");
            if(u.getRole().getName()==UserRole.ADMIN && u.getActive() && users.countByRole_NameAndActiveTrue(UserRole.ADMIN)<=1) throw ManagementException.conflict("Потрібен активний адміністратор");
            if(role!=UserRole.DOCTOR && doctors.existsByUser_Id(id)) throw ManagementException.conflict("Користувач із профілем лікаря повинен мати роль лікаря");
            u.setRole(roles.findByName(role).orElseThrow(ManagementException::missing));
        }
        users.flush(); return info(u);
    }
}

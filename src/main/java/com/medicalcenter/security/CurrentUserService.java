package com.medicalcenter.security;

import com.medicalcenter.enums.UserRole;
import com.medicalcenter.repository.DoctorRepository;
import com.medicalcenter.repository.UserRepository;
import java.util.Optional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CurrentUserService {
    public record CurrentUser(Long id, String username, UserRole role, Long doctorId, boolean active) { }
    private final UserRepository users;
    private final DoctorRepository doctors;
    public CurrentUserService(UserRepository users, DoctorRepository doctors) { this.users = users; this.doctors = doctors; }
    @Transactional(readOnly = true)
    public Optional<CurrentUser> findByUsername(String username) {
        return users.findByUsername(username).map(user -> new CurrentUser(user.getId(), user.getUsername(),
                user.getRole().getName(), doctors.findByUser_Id(user.getId()).map(d -> d.getId()).orElse(null),
                Boolean.TRUE.equals(user.getActive())));
    }
    @Transactional(readOnly = true)
    public CurrentUser requireCurrent() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) throw new AccessDeniedException("Access denied");
        CurrentUser current = findByUsername(auth.getName()).filter(CurrentUser::active).orElseThrow(() -> new AccessDeniedException("Access denied"));
        if (auth.getAuthorities().stream().noneMatch(a -> a.getAuthority().equals("ROLE_" + current.role().name())))
            throw new AccessDeniedException("Access denied");
        return current;
    }
    public boolean hasRole(String role) {
        try { return requireCurrent().role().name().equals(role); }
        catch (AccessDeniedException ex) { return false; }
    }
}

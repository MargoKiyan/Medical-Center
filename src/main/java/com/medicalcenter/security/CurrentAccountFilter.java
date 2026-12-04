package com.medicalcenter.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class CurrentAccountFilter extends OncePerRequestFilter {
    private final CurrentUserService currentUsers;
    public CurrentAccountFilter(CurrentUserService currentUsers) { this.currentUsers = currentUsers; }
    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            var current = currentUsers.findByUsername(auth.getName());
            boolean valid = current.filter(CurrentUserService.CurrentUser::active)
                    .filter(u -> auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_" + u.role().name())))
                    .isPresent();
            if (!valid) {
                SecurityContextHolder.clearContext();
                var session = request.getSession(false);
                if (session != null) session.invalidate();
            }
        }
        chain.doFilter(request, response);
    }
}

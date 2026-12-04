package com.medicalcenter.security;

import com.medicalcenter.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MedicalUserDetailsService implements UserDetailsService {
    private final UserRepository users;
    private final UsernameNormalizer normalizer;

    public MedicalUserDetailsService(UserRepository users, UsernameNormalizer normalizer) {
        this.users = users;
        this.normalizer = normalizer;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) {
        String normalized;
        try {
            normalized = normalizer.normalize(username);
        } catch (IllegalArgumentException ex) {
            throw new UsernameNotFoundException("User not found");
        }
        var user = users.findByUsername(normalized)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        return org.springframework.security.core.userdetails.User.withUsername(user.getUsername())
                .password(user.getPasswordHash())
                .authorities("ROLE_" + user.getRole().getName().name())
                .disabled(!user.getActive())
                .build();
    }
}

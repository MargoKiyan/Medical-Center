package com.medicalcenter.security;

import com.medicalcenter.view.LoginView;
import com.vaadin.flow.spring.security.VaadinSecurityConfigurer;
import com.vaadin.flow.spring.security.RequestUtil;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.http.HttpStatus;

@Configuration(proxyBeanMethods = false)
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, MedicalUserDetailsService users,
                                            PasswordEncoder encoder, RequestUtil vaadinRequests, CurrentUserService currentUsers) throws Exception {
        var provider = new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(encoder);
        http.authenticationProvider(provider);
        http.addFilterAfter(new CurrentAccountFilter(currentUsers), SecurityContextHolderFilter.class);
        http.sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                .sessionFixation(fixation -> fixation.changeSessionId()));
        http.authorizeHttpRequests(auth -> auth
                .requestMatchers(org.springframework.http.HttpMethod.GET, "/medical-center.css", "/medical-login.jpg").permitAll()
                .requestMatchers("/api/medical-records", "/api/medical-records/**").hasRole("DOCTOR")
                .requestMatchers("/api/appointments/*/complete", "/api/appointments/*/medical-record").hasRole("DOCTOR")
                .requestMatchers("/api/appointments", "/api/appointments/**").hasAnyRole("ADMIN", "RECEPTIONIST", "DOCTOR")
                .requestMatchers("/api/schedules", "/api/schedules/**").hasAnyRole("ADMIN", "RECEPTIONIST", "DOCTOR")
                .requestMatchers("/api/users", "/api/users/**", "/api/statistics", "/api/statistics/**").hasRole("ADMIN")
                .requestMatchers("/api/doctors/*/services", "/api/doctors/*/services/**").hasRole("ADMIN")
                .requestMatchers("/api/patients", "/api/patients/**", "/api/specialties", "/api/specialties/**", "/api/doctors", "/api/doctors/**", "/api/services", "/api/services/**").hasAnyRole("ADMIN", "RECEPTIONIST"));
        http.exceptionHandling(errors -> errors.defaultAuthenticationEntryPointFor(
                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED), PathPatternRequestMatcher.withDefaults().matcher("/api/**")));
        http.csrf(csrf -> csrf.ignoringRequestMatchers(request ->
                "/".equals(request.getServletPath()) && vaadinRequests.isFrameworkInternalRequest(request)));
        http.with(VaadinSecurityConfigurer.vaadin(), configurer -> configurer
                .loginView(LoginView.class, "/login?logout")
                .enableCsrfConfiguration(false));
        return http.build();
    }
}

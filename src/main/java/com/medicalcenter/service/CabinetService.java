package com.medicalcenter.service;

import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

@Service
public class CabinetService {
    @PreAuthorize("@currentUserService.hasRole('ADMIN')")
    public List<String> administratorModules() {
        return List.of("Користувачі", "Пацієнти", "Лікарі", "Спеціальності", "Медичні послуги", "Графіки роботи", "Прийоми", "Статистика");
    }
    @PreAuthorize("@currentUserService.hasRole('RECEPTIONIST')")
    public List<String> receptionistModules() {
        return List.of("Пацієнти", "Лікарі та послуги", "Робочі графіки", "Прийоми", "Історія відвідувань");
    }
    @PreAuthorize("@currentUserService.hasRole('DOCTOR')")
    public List<String> doctorModules() {
        return List.of("Мій розклад", "Мої прийоми", "Медичні записи");
    }
}

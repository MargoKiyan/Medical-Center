package com.medicalcenter.view;

import com.medicalcenter.security.CurrentUserService;
import com.medicalcenter.service.CabinetService;
import com.medicalcenter.management.StatisticsService;
import com.medicalcenter.enums.UserRole;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

@Route(value = "", layout = MainLayout.class)
@PermitAll
public class HomeView extends CabinetContent {
    public HomeView(CurrentUserService users, CabinetService cabinets, StatisticsService statistics) {
        super(switch (users.requireCurrent().role()) { case ADMIN -> "Кабінет адміністратора"; case RECEPTIONIST -> "Кабінет реєстратора"; case DOCTOR -> "Кабінет лікаря"; },
              switch (users.requireCurrent().role()) { case ADMIN -> java.util.List.of(); case RECEPTIONIST -> cabinets.receptionistModules(); case DOCTOR -> cabinets.doctorModules(); });
        if (users.requireCurrent().role() == UserRole.ADMIN) {
            AdminView.populate(this, statistics);
        }
    }
}

package com.medicalcenter.view;

import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import java.util.List;

public class CabinetContent extends VerticalLayout {
    protected CabinetContent(String title, List<String> modules) {
        setPadding(true); setSpacing(false); setWidthFull();
        addClassName("mc-page");
        add(Ui.heading(title));
        if (modules.isEmpty()) return;
        var grid = new Div(); grid.addClassName("mc-cabinet-grid");
        for (String module : modules) {
            Class<? extends com.vaadin.flow.component.Component> target=switch(module) {
                case "Пацієнти" -> PatientsView.class; case "Користувачі" -> UsersView.class; case "Лікарі", "Лікарі та послуги" -> DoctorsView.class;
                case "Статистика" -> StatisticsView.class; case "Спеціальності" -> SpecialtiesView.class; case "Медичні послуги" -> MedicalServicesView.class;
                case "Графіки роботи", "Робочі графіки", "Мій розклад" -> SchedulesView.class;
                case "Прийоми", "Мої прийоми" -> AppointmentsView.class;
                case "Медичні записи" -> MedicalRecordsView.class;
                case "Історія відвідувань" -> PatientsView.class;
                default -> throw new IllegalArgumentException("Невідомий модуль кабінету: " + module);
            };
            var card = new Div(new com.vaadin.flow.router.RouterLink(module, target));
            card.addClassName("mc-module"); grid.add(card);
        }
        add(grid);
    }
}

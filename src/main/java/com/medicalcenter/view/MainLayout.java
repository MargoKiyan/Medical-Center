package com.medicalcenter.view;

import com.medicalcenter.security.CurrentUserService;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.spring.security.AuthenticationContext;
import jakarta.annotation.security.PermitAll;

@PermitAll
public class MainLayout extends AppLayout {
    public MainLayout(CurrentUserService users, AuthenticationContext auth) {
        var user = users.requireCurrent();
        String role = switch (user.role()) { case ADMIN -> "Адміністратор"; case RECEPTIONIST -> "Реєстратор"; case DOCTOR -> "Лікар"; };
        addClassName("mc-shell");
        var toggle = new DrawerToggle();
        toggle.setAriaLabel("Відкрити або закрити навігацію");
        var identity = new Span(user.username() + " · " + role);
        identity.addClassName("mc-identity");
        var avatar = new Avatar(user.username());
        avatar.getElement().setAttribute("title", user.username() + " · " + role);
        var account = new HorizontalLayout(avatar, identity);
        account.setAlignItems(HorizontalLayout.Alignment.CENTER);
        account.addClassName("mc-account");
        var logout = new Button("Вийти", e -> auth.logout());
        logout.addThemeVariants(ButtonVariant.TERTIARY);
        var brand = new Span("Medical Center");
        brand.addClassName("mc-brand");
        var header = new HorizontalLayout(toggle, brand, account, logout);
        header.addClassName("mc-header");
        addToNavbar(header);
        var work = new SideNav("Робочий простір");
        work.addItem(item("Головна", HomeView.class, VaadinIcon.HOME));
        work.addItem(item("Графіки роботи", SchedulesView.class, VaadinIcon.CLOCK));
        work.addItem(item("Прийоми", AppointmentsView.class, VaadinIcon.CALENDAR));
        var groups = new VerticalLayout(work);
        groups.addClassName("mc-nav");
        if (user.role() == com.medicalcenter.enums.UserRole.DOCTOR) {
            work.addItem(item("Медичні записи", MedicalRecordsView.class, VaadinIcon.FILE_TEXT));
        } else {
            var directory = new SideNav("Довідники");
            directory.addItem(item("Пацієнти", PatientsView.class, VaadinIcon.USERS),
                    item("Лікарі", DoctorsView.class, VaadinIcon.USER),
                    item("Спеціальності", SpecialtiesView.class, VaadinIcon.LIST),
                    item("Медичні послуги", MedicalServicesView.class, VaadinIcon.CLIPBOARD));
            groups.add(directory);
        }
        if (user.role() == com.medicalcenter.enums.UserRole.ADMIN) {
            var admin = new SideNav("Адміністрування");
            admin.addItem(item("Користувачі", UsersView.class, VaadinIcon.USERS),
                    item("Статистика", StatisticsView.class, VaadinIcon.CHART));
            groups.add(admin);
        }
        var navigation = new Scroller(groups);
        navigation.setWidthFull();
        addToDrawer(navigation);
    }

    private static SideNavItem item(String label, Class<? extends Component> view, VaadinIcon icon) {
        return new SideNavItem(label, view, icon.create());
    }
}

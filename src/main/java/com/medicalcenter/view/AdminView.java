package com.medicalcenter.view;

import com.medicalcenter.management.StatisticsService;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import jakarta.annotation.security.RolesAllowed;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Route(value = "admin", layout = MainLayout.class)
@RolesAllowed("ADMIN")
public class AdminView extends CabinetContent {
    public AdminView(StatisticsService statistics) {
        super("Кабінет адміністратора", List.of());
        populate(this, statistics);
    }

    static void populate(CabinetContent view, StatisticsService statistics) {
        var today = LocalDate.now(ZoneId.of("Europe/Kyiv"));
        var from = today.withDayOfMonth(1);
        var summary = statistics.summary(from, today);
        var metrics = new Div(
                metric("Усього пацієнтів", summary.patients(),
                        Ui.number(summary.activePatients()) + " активних", VaadinIcon.USERS),
                metric("Активні лікарі", summary.activeDoctors(),
                        Ui.number(summary.activeServices()) + " активних послуг", VaadinIcon.USER),
                metric("Прийоми цього місяця", summary.appointments(),
                        Ui.number(summary.completed()) + " завершено", VaadinIcon.CALENDAR));
        metrics.addClassName("mc-metrics");

        var distribution = new Div(new H2("Прийоми за статусами"));
        distribution.addClassNames("mc-dashboard-panel", "mc-dashboard-distribution");
        for (var status : statistics.statuses(from, today)) {
            var track = new Div();
            track.addClassName("mc-chart-track");
            track.getElement().setAttribute("aria-hidden", "true");
            var fill = new Div();
            fill.addClassName("mc-chart-bar");
            fill.setWidth((summary.appointments() == 0 ? 0
                    : 100.0 * status.count() / summary.appointments()) + "%");
            track.add(fill);
            var row = new Div(new Span(statusLabel(status.status())), new Span(Ui.number(status.count())), track);
            row.addClassName("mc-chart-row");
            distribution.add(row);
        }
        var links = new Div(new H2("Робочі дії"),
                new RouterLink("Знайти пацієнта", PatientsView.class),
                new RouterLink("Переглянути прийоми", AppointmentsView.class),
                new RouterLink("Відкрити звіт", StatisticsView.class));
        links.addClassNames("mc-dashboard-panel", "mc-dashboard-links");
        var panels = new Div(distribution, links);
        panels.addClassName("mc-dashboard-panels");
        var period = new Paragraph(Ui.date(from) + " – " + Ui.date(today));
        period.addClassName("mc-secondary-text");
        view.add(period, metrics, panels);
    }

    private static Div metric(String label, long value, String detail, VaadinIcon glyph) {
        var icon = glyph.create();
        icon.addClassName("mc-metric-icon");
        icon.getElement().setAttribute("aria-hidden", "true");
        var number = new Span(Ui.number(value));
        number.addClassName("mc-metric-value");
        var description = new Span(detail);
        description.addClassName("mc-secondary-text");
        return new Div(icon, new Span(label), number, description);
    }

    private static String statusLabel(String status) {
        return switch (status) {
            case "SCHEDULED" -> "Заплановано";
            case "ARRIVED" -> "Прибули";
            case "IN_PROGRESS" -> "На консультації";
            case "COMPLETED" -> "Завершено";
            case "CANCELLED" -> "Скасовано";
            case "NO_SHOW" -> "Неявки";
            default -> status;
        };
    }
}

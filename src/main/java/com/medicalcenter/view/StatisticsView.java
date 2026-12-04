package com.medicalcenter.view;

import com.medicalcenter.management.StatisticsService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.orderedlayout.*;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import java.time.*;

@Route(value="statistics",layout=MainLayout.class) @RolesAllowed("ADMIN")
public class StatisticsView extends VerticalLayout {
    private static final ZoneId ZONE=ZoneId.of("Europe/Kyiv");
    private final StatisticsService service;
    private final DatePicker from=Ui.picker("Від"),to=Ui.picker("До включно");
    private final Div summary=new Div(),chart=new Div();
    private final Grid<StatisticsService.StatusCount> statuses=Ui.grid(StatisticsService.StatusCount.class,false);
    private final Grid<StatisticsService.MonthCount> months=Ui.grid(StatisticsService.MonthCount.class,false);
    private final Grid<StatisticsService.DoctorCount> doctors=Ui.grid(StatisticsService.DoctorCount.class,false);
    private final Grid<StatisticsService.ServiceCount> services=Ui.grid(StatisticsService.ServiceCount.class,false);
    private final Grid<StatisticsService.PatientRow> patients=Ui.grid(StatisticsService.PatientRow.class,false);
    private final Div monthlyChart = new Div();
    private final Div popularChart = new Div();
    private static final int PAGE_SIZE = 20;
    private Runnable updateDoctorPager, updateServicePager, updatePatientPager;
    private LocalDate appliedFrom, appliedTo;
    private int doctorPage,servicePage,patientPage;
    private long doctorTotal,serviceTotal,patientTotal;
    private final Span doctorPageText=new Span(),servicePageText=new Span(),patientPageText=new Span();
    public StatisticsView(StatisticsService service){this.service=service;setWidthFull();addClassName("mc-page");add(new H1("Статистика медичного центру"));
        LocalDate today=LocalDate.now(ZONE);from.setValue(today.withDayOfMonth(1));to.setValue(today);
        var apply=new Button("Показати",e->filterRefresh());
        var month=new Button("Поточний місяць",e->{LocalDate d=LocalDate.now(ZONE);from.setValue(d.withDayOfMonth(1));to.setValue(d);filterRefresh();});
        var days=new Button("Останні 30 днів",e->{LocalDate d=LocalDate.now(ZONE);from.setValue(d.minusDays(29));to.setValue(d);filterRefresh();});
        var year=new Button("Рік",e->{LocalDate d=LocalDate.now(ZONE);from.setValue(d.minusDays(365));to.setValue(d);filterRefresh();});
        var export = new Button("Друк / PDF", e -> printReport());
        export.addThemeVariants(ButtonVariant.PRIMARY);
        var filters=new HorizontalLayout(from,to,apply,month,days,year,export);filters.setAlignItems(Alignment.END);filters.getStyle().set("flex-wrap","wrap");add(filters,summary);
        statuses.addColumn(x->statusName(x.status())).setHeader("Статус").setWidth("165px").setAutoWidth(false).setFlexGrow(0);statuses.addColumn(x->Ui.number(x.count())).setHeader("Прийомів").setWidth("190px").setAutoWidth(false).setFlexGrow(1);
        months.addColumn(x->Ui.month(x.month())).setHeader("Місяць").setWidth("190px").setAutoWidth(false).setFlexGrow(1);months.addColumn(x->statusName(x.status())).setHeader("Статус").setWidth("165px").setAutoWidth(false).setFlexGrow(0);months.addColumn(x->Ui.number(x.count())).setHeader("Прийомів").setWidth("190px").setAutoWidth(false).setFlexGrow(1);
        doctors.addColumn(StatisticsService.DoctorCount::name).setHeader("Лікар").setWidth("190px").setAutoWidth(false).setFlexGrow(1);doctors.addColumn(x->Ui.number(x.appointments())).setHeader("Усі прийоми").setWidth("190px").setAutoWidth(false).setFlexGrow(1);doctors.addColumn(x->Ui.number(x.completed())).setHeader("Завершені").setWidth("190px").setAutoWidth(false).setFlexGrow(1);
        services.addColumn(StatisticsService.ServiceCount::name).setHeader("Послуга").setWidth("190px").setAutoWidth(false).setFlexGrow(1);services.addColumn(x->Ui.number(x.completed())).setHeader("Завершені прийоми").setWidth("190px").setAutoWidth(false).setFlexGrow(1);
        patients.addColumn(StatisticsService.PatientRow::cardNumber).setHeader("Картка").setWidth("130px").setAutoWidth(false).setFlexGrow(0);patients.addColumn(StatisticsService.PatientRow::lastName).setHeader("Прізвище").setWidth("190px").setAutoWidth(false).setFlexGrow(1);patients.addColumn(StatisticsService.PatientRow::firstName).setHeader("Ім’я").setWidth("190px").setAutoWidth(false).setFlexGrow(1);
        for(var g:new Grid<?>[]{statuses,months,doctors,services,patients})g.setAllRowsVisible(true);
        chart.addClassNames("mc-dashboard-panel", "mc-report-chart");
        monthlyChart.addClassNames("mc-dashboard-panel", "mc-report-chart");
        popularChart.addClassNames("mc-dashboard-panel", "mc-report-chart");
        add(new H2("Розподіл прийомів за статусами"), chart, statuses,
                new H2("Динаміка за місяцями"), monthlyChart, months,
                new H2("Найпопулярніші послуги за період"), popularChart,
                new H2("Статистика лікарів"), doctors);
        updateDoctorPager = pager(doctorPageText, delta -> doctorPage += delta, () -> doctorPage, () -> doctorTotal);
        add(new H2("Популярність послуг: завершені прийоми"), services);
        updateServicePager = pager(servicePageText, delta -> servicePage += delta, () -> servicePage, () -> serviceTotal);
        add(new H2("Пацієнти без завершених відвідувань за всю історію"), patients);
        updatePatientPager = pager(patientPageText, delta -> patientPage += delta, () -> patientPage, () -> patientTotal);
        filterRefresh();
    }
    private void printReport() {
        var a = appliedFrom;
        var b = appliedTo;
        var report = new StringBuilder();
        var totals = service.summary(a, b);
        report.append("<h1>Статистика медичного центру</h1><p>Період: ")
                .append(a).append(" – ").append(b).append("</p><p>Пацієнти: ")
                .append(totals.patients()).append(" · Активні пацієнти: ").append(totals.activePatients())
                .append(" · Активні лікарі: ").append(totals.activeDoctors())
                .append(" · Активні послуги: ").append(totals.activeServices())
                .append("</p><p>Прийоми: ").append(totals.appointments())
                .append(" · Завершені: ").append(totals.completed())
                .append(" · Скасовані: ").append(totals.cancelled())
                .append(" · Неявки: ").append(totals.noShows())
                .append("</p><p>Вартість завершених прийомів: ").append(escape(Ui.money(totals.completedValue()))).append("</p>");
        report.append("<h2>Прийоми за статусами</h2><table><tr><th>Статус</th><th>Кількість</th></tr>");
        service.statuses(a, b).forEach(row -> report.append("<tr><td>").append(escape(statusName(row.status())))
                .append("</td><td>").append(row.count()).append("</td></tr>"));
        report.append("</table><h2>Динаміка за місяцями</h2><table><tr><th>Місяць</th><th>Статус</th><th>Кількість</th></tr>");
        service.monthly(a, b).forEach(row -> report.append("<tr><td>").append(escape(Ui.month(row.month())))
                .append("</td><td>").append(escape(statusName(row.status()))).append("</td><td>").append(row.count()).append("</td></tr>"));
        report.append("</table><h2>Статистика лікарів</h2><table><tr><th>Лікар</th><th>Усі прийоми</th><th>Завершені</th></tr>");
        for (int page = 0; ; page++) {
            var rows = service.doctors(a, b, page, 100);
            rows.items().forEach(row -> report.append("<tr><td>").append(escape(row.name())).append("</td><td>")
                    .append(row.appointments()).append("</td><td>").append(row.completed()).append("</td></tr>"));
            if ((long) (page + 1) * 100 >= rows.total()) break;
        }
        report.append("</table><h2>Популярність послуг</h2><table><tr><th>Послуга</th><th>Завершені прийоми</th></tr>");
        for (int page = 0; ; page++) {
            var rows = service.services(a, b, page, 100);
            rows.items().forEach(row -> report.append("<tr><td>").append(escape(row.name())).append("</td><td>")
                    .append(row.completed()).append("</td></tr>"));
            if ((long) (page + 1) * 100 >= rows.total()) break;
        }
        report.append("</table><h2>Пацієнти без завершених відвідувань за всю історію</h2><table><tr><th>Картка</th><th>Прізвище</th><th>Ім’я</th></tr>");
        for (int page = 0; ; page++) {
            var rows = service.patientsWithoutCompleted(page, 100);
            rows.items().forEach(row -> report.append("<tr><td>").append(escape(row.cardNumber())).append("</td><td>")
                    .append(escape(row.lastName())).append("</td><td>").append(escape(row.firstName())).append("</td></tr>"));
            if ((long) (page + 1) * 100 >= rows.total()) break;
        }
        report.append("</table>");
        getUI().ifPresent(ui -> ui.getPage().executeJs("""
                const frame = document.createElement('iframe');
                frame.style.cssText = 'position:fixed;width:0;height:0;border:0';
                document.body.appendChild(frame);
                const doc = frame.contentDocument;
                doc.open();
                doc.write('<!doctype html><html lang="uk"><head><meta charset="utf-8"><title>Статистика Medical Center</title><style>body{font:12pt Arial,sans-serif;color:#172f49}h1{font-size:20pt}h2{font-size:15pt;margin-top:24px}table{width:100%;border-collapse:collapse}th,td{border:1px solid #ccc;padding:6px;text-align:left}tr{break-inside:avoid}@page{margin:15mm}</style></head><body>' + $0 + '</body></html>');
                doc.close();
                frame.contentWindow.focus();
                frame.contentWindow.print();
                setTimeout(() => frame.remove(), 60000);
                """, report.toString()));
    }

    private static String escape(String text) {
        return text == null ? "" : text.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }

    private static String statusName(String status){return switch(status){case "SCHEDULED"->"Заплановано";case "ARRIVED"->"Прибув";case "IN_PROGRESS"->"На консультації";case "COMPLETED"->"Завершено";case "CANCELLED"->"Скасовано";case "NO_SHOW"->"Неявка";default->status;};}
    private Runnable pager(Span label, java.util.function.IntConsumer move,
                           java.util.function.IntSupplier current, java.util.function.LongSupplier total) {
        var previous = new Button("Попередня", event -> { move.accept(-1); refresh(); });
        var next = new Button("Наступна", event -> { move.accept(1); refresh(); });
        var controls = Ui.pagination(previous, label, next);
        controls.setAlignItems(Alignment.CENTER);
        add(controls);
        return () -> {
            int page = current.getAsInt();
            long count = total.getAsLong();
            long pages = Math.max(1, (count + PAGE_SIZE - 1) / PAGE_SIZE);
            previous.setEnabled(page > 0);
            next.setEnabled(page + 1 < pages);
            label.setText("Сторінка " + (page + 1) + " з " + pages + " · Усього " + Ui.number(count));
        };
    }

    private record ChartValue(String label, long count) {}

    private static void renderChart(Div chart, java.util.List<ChartValue> values, long scale) {
        chart.removeAll();
        if (values.isEmpty() || scale == 0) {
            chart.add(new Span("За вибраний період даних немає."));
            return;
        }
        for (var value : values) {
            var track = new Div();
            track.addClassName("mc-chart-track");
            track.getElement().setAttribute("aria-hidden", "true");
            var bar = new Div();
            bar.addClassName("mc-chart-bar");
            bar.setWidth(100.0 * value.count() / scale + "%");
            track.add(bar);
            var row = new Div(new Span(value.label()), new Span(Ui.number(value.count())), track);
            row.addClassName("mc-chart-row");
            chart.add(row);
        }
    }

    private static long maximum(java.util.List<ChartValue> values) {
        return values.stream().mapToLong(ChartValue::count).max().orElse(0);
    }
    private void filterRefresh() {
        try {
            var range = new StatisticsService.Range(from.getValue(), to.getValue());
            appliedFrom = range.from();
            appliedTo = range.to();
        } catch (IllegalArgumentException ex) {
            com.vaadin.flow.component.notification.Notification.show(
                    "Перевірте період: не більше 366 календарних днів");
            return;
        }
        doctorPage = servicePage = patientPage = 0;
        refresh();
    }
    private void refresh(){var a=appliedFrom;var b=appliedTo;var s=service.summary(a,b);summary.removeAll(); summary.getStyle().set("display","flex").set("flex-wrap","wrap").set("gap","1rem"); for(String label:new String[]{"Пацієнти: "+s.patients()+" (активні: "+s.activePatients()+")","Активні лікарі: "+s.activeDoctors()+"; послуги: "+s.activeServices(),"Прийоми: "+s.appointments()+"; завершено: "+s.completed()+"; скасовано: "+s.cancelled()+"; неявок: "+s.noShows(),"Загальна вартість завершених прийомів: "+Ui.money(s.completedValue())}){var card=new Div();card.setText(label);card.addClassName("mc-summary-item");summary.add(card);}
        var statusRows = service.statuses(a, b);
        renderChart(chart, statusRows.stream().map(row -> new ChartValue(statusName(row.status()), row.count())).toList(),
                statusRows.stream().mapToLong(StatisticsService.StatusCount::count).sum());
        statuses.setItems(statusRows);

        var monthRows = service.monthly(a, b);
        var counts = new java.util.TreeMap<LocalDate, Long>();
        for (LocalDate month = a.withDayOfMonth(1); !month.isAfter(b); month = month.plusMonths(1)) {
            counts.put(month, 0L);
        }
        monthRows.forEach(row -> counts.merge(row.month(), row.count(), Long::sum));
        var trend = counts.entrySet().stream().map(row -> new ChartValue(Ui.month(row.getKey()), row.getValue())).toList();
        renderChart(monthlyChart, trend, maximum(trend));
        months.setItems(monthRows);

        var doctorRows = service.doctors(a, b, doctorPage, PAGE_SIZE);
        doctorTotal = doctorRows.total();
        doctors.setItems(doctorRows.items());
        updateDoctorPager.run();

        var serviceRows = service.services(a, b, servicePage, PAGE_SIZE);
        serviceTotal = serviceRows.total();
        services.setItems(serviceRows.items());
        updateServicePager.run();
        var topRows = servicePage == 0 ? serviceRows.items() : service.services(a, b, 0, 5).items();
        var top = topRows.stream().filter(row -> row.completed() > 0).limit(5)
                .map(row -> new ChartValue(row.name(), row.completed())).toList();
        renderChart(popularChart, top, maximum(top));

        var patientRows = service.patientsWithoutCompleted(patientPage, PAGE_SIZE);
        patientTotal = patientRows.total();
        patients.setItems(patientRows.items());
        updatePatientPager.run();
    }
}

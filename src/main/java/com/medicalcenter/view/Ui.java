package com.medicalcenter.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.menubar.MenuBar;
import com.vaadin.flow.component.menubar.MenuBarVariant;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.textfield.TextArea;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAccessor;
import java.util.List;
import java.util.Locale;

final class Ui {
    private static final Locale UK = Locale.forLanguageTag("uk-UA");
    private static final ZoneId KYIV = ZoneId.of("Europe/Kyiv");

    private Ui() {}

    static Span stateBadge(boolean active, String activeLabel, String inactiveLabel) {
        var badge = new Span(active ? activeLabel : inactiveLabel);
        badge.addClassName(active ? "mc-patient-active" : "mc-patient-archived");
        return badge;
    }

    static HorizontalLayout pagination(Component... controls) {
        var row = new HorizontalLayout(controls);
        row.addClassName("mc-pagination");
        return row;
    }

    static H1 heading(String title) {
        var heading = new H1(title);
        heading.addClassName("mc-page-heading");
        return heading;
    }

    static DatePicker picker(String label) {
        var picker = new DatePicker(label);
        picker.setLocale(UK);
        picker.setI18n(new DatePicker.DatePickerI18n()
                .setDateFormat("dd.MM.yyyy")
                .setFirstDayOfWeek(1)
                .setToday("Сьогодні")
                .setCancel("Скасувати")
                .setMonthNames(List.of("Січень", "Лютий", "Березень", "Квітень", "Травень", "Червень",
                        "Липень", "Серпень", "Вересень", "Жовтень", "Листопад", "Грудень"))
                .setWeekdays(List.of("Неділя", "Понеділок", "Вівторок", "Середа", "Четвер", "П’ятниця", "Субота"))
                .setWeekdaysShort(List.of("Нд", "Пн", "Вт", "Ср", "Чт", "Пт", "Сб")));
        return picker;
    }

    static String date(TemporalAccessor date) { return format(date, "dd.MM.yyyy"); }
    static String time(TemporalAccessor time) { return format(time, "HH:mm"); }
    static String dateTime(TemporalAccessor time) { return format(time, "dd.MM.yyyy HH:mm"); }
    static String month(TemporalAccessor date) { return format(date, "LLLL yyyy"); }

    private static String format(TemporalAccessor value, String pattern) {
        if (value == null) return "—";
        return DateTimeFormatter.ofPattern(pattern, UK).withZone(KYIV).format(value);
    }

    static String number(Number value) { return NumberFormat.getIntegerInstance(UK).format(value); }

    static String money(BigDecimal value) {
        var format = NumberFormat.getNumberInstance(UK);
        format.setMinimumFractionDigits(2);
        format.setMaximumFractionDigits(2);
        return format.format(value) + "\u00a0грн";
    }

    static Dialog dialog() {
        var dialog = new Dialog();
        dialog.addClassName("mc-dialog");
        dialog.setMaxWidth("calc(100vw - 24px)");
        dialog.setMaxHeight("calc(100dvh - 24px)");
        return dialog;
    }

    static FormLayout form(Component... fields) {
        var layout = new FormLayout();
        layout.addClassName("mc-form");
        layout.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1),
                new FormLayout.ResponsiveStep("480px", 2));
        for (Component field : fields) {
            layout.add(field, field instanceof TextArea || field instanceof com.vaadin.flow.component.html.Span ? 2 : 1);
        }
        return layout;
    }

    static <T> Grid<T> grid(Class<T> type, boolean autoColumns) {
        var grid = new Grid<>(type, autoColumns);
        grid.addClassName("mc-data-grid");
        grid.setEmptyStateText("За цими умовами записів немає.");
        return grid;
    }

    static MenuBar actions(Button... buttons) {
        var menu = new MenuBar();
        menu.addClassName("mc-actions");
        menu.setWidth("max-content");
        menu.addThemeVariants(MenuBarVariant.TERTIARY);
        var icon = VaadinIcon.ELLIPSIS_DOTS_H.create();
        icon.getElement().setAttribute("aria-hidden", "true");
        var trigger = menu.addItem(icon);
        trigger.getElement().setAttribute("aria-label", "Дії");
        trigger.getElement().setAttribute("title", "Дії");
        var submenu = trigger.getSubMenu();
        for (Button button : buttons) {
            if (button.isVisible()) {
                submenu.addItem(button.getText(), event -> button.click()).setEnabled(button.isEnabled());
            }
        }
        return menu;
    }
}

package com.medicalcenter.view;

import com.medicalcenter.enums.*;
import com.medicalcenter.management.*;
import com.medicalcenter.patient.*;
import com.medicalcenter.security.CurrentUserService;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.orderedlayout.*;
import com.vaadin.flow.component.textfield.*;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import java.time.*;
import java.time.format.TextStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

@Route(value="appointments",layout=MainLayout.class) @RolesAllowed({"ADMIN","RECEPTIONIST","DOCTOR"})
public class AppointmentsView extends ManagementPage<AppointmentService.Info> {
    private static final ZoneId ZONE=ZoneId.of("Europe/Kyiv");
    private final AppointmentService service;private final MedicalRecordService medicalRecords;private final DoctorScheduleService schedules;private final PatientService patients;private final boolean staff;
    private final DatePicker date=Ui.picker("Дата");private final ComboBox<DoctorScheduleService.DoctorChoice> doctor=new ComboBox<>("Лікар");
    private final ComboBox<PatientResponse> patient=new ComboBox<>("Пацієнт");private final ComboBox<AppointmentStatus> status=new ComboBox<>("Статус");
    private final Grid<AppointmentService.Info> grid=Ui.grid(AppointmentService.Info.class,false);private final HorizontalLayout week=new HorizontalLayout();
    private enum Display { DAY, WEEK, LIST }
    private final ComboBox<Display> display = new ComboBox<>("Вигляд");
    private final Span period = new Span();
    private HorizontalLayout paginator;

    public AppointmentsView(AppointmentService service,MedicalRecordService medicalRecords,DoctorScheduleService schedules,PatientService patients,CurrentUserService current){
        super("Прийоми");this.service=service;this.medicalRecords=medicalRecords;this.schedules=schedules;this.patients=patients;staff=current.requireCurrent().role()!=UserRole.DOCTOR;
        date.setValue(LocalDate.now(ZONE));date.addValueChangeListener(e->{page=0;refresh();});status.setItems(AppointmentStatus.values());status.setItemLabelGenerator(AppointmentsView::label);status.setClearButtonVisible(true);status.addValueChangeListener(e->{page=0;refresh();});
        var filters=new HorizontalLayout();if(staff){configureDoctor(doctor);configurePatient(patient);doctor.setClearButtonVisible(true);patient.setClearButtonVisible(true);doctor.addValueChangeListener(e->{page=0;refresh();});patient.addValueChangeListener(e->{page=0;refresh();});filters.add(doctor,patient);}
        display.setItems(Display.values());
        display.setItemLabelGenerator(value -> switch (value) {
            case DAY -> "День";
            case WEEK -> "Тиждень";
            case LIST -> "Список";
        });
        display.setValue(Display.LIST);
        display.addValueChangeListener(event -> { page = 0; refresh(); });
        filters.add(date,status,display,new Button("Назад",e->date.setValue(selectedDate().minusDays(display.getValue()==Display.DAY?1:7))),new Button("Уперед",e->date.setValue(selectedDate().plusDays(display.getValue()==Display.DAY?1:7))),new Button("Сьогодні",e->date.setValue(LocalDate.now(ZONE))));
        if(staff)filters.add(new Button("Записати на прийом",e->booking()));filters.setAlignItems(Alignment.END);filters.getStyle().set("flex-wrap","wrap");
        week.addClassName("mc-calendar");
        grid.addColumn(a->Ui.dateTime(a.localStart())).setHeader("Початок").setWidth("165px").setAutoWidth(false).setFlexGrow(0);grid.addColumn(AppointmentService.Info::patientName).setHeader("Пацієнт").setWidth("190px").setAutoWidth(false).setFlexGrow(1);grid.addColumn(AppointmentService.Info::doctorName).setHeader("Лікар").setWidth("190px").setAutoWidth(false).setFlexGrow(1);grid.addColumn(AppointmentService.Info::serviceName).setHeader("Послуга").setWidth("190px").setAutoWidth(false).setFlexGrow(1);
        grid.addComponentColumn(a->{var badge=new Span(label(a.status()));badge.addClassName("mc-status");badge.getElement().setAttribute("data-status",a.status().name());return badge;}).setHeader("Статус").setWidth("165px").setAutoWidth(false).setFlexGrow(0);
        grid.addComponentColumn(this::appointmentMenu).setHeader("").setWidth("96px").setAutoWidth(false).setFlexGrow(0).setFrozenToEnd(true);grid.setAllRowsVisible(true);paginator=paging();add(filters,period,week,grid,paginator);refresh();
    }
    private LocalDate selectedDate(){return date.getValue()==null?LocalDate.now(ZONE):date.getValue();}
    private void configureDoctor(ComboBox<DoctorScheduleService.DoctorChoice> c){c.setItemLabelGenerator(DoctorScheduleService.DoctorChoice::label);c.setItems(q->schedules.doctors(q.getFilter().orElse(null),q.getPage(),Math.min(100,q.getPageSize())).stream());}
    private void configurePatient(ComboBox<PatientResponse> c){c.setItemLabelGenerator(p->p.lastName()+" "+p.firstName()+" · "+p.cardNumber());c.setItems(q->patients.search(null,q.getFilter().orElse(null),true,q.getPage(),Math.min(100,q.getPageSize()),"lastName",false).stream());}
    private static String label(AppointmentStatus s){return switch(s){case SCHEDULED->"Заплановано";case ARRIVED->"Прибув";case IN_PROGRESS->"На консультації";case COMPLETED->"Завершено";case CANCELLED->"Скасовано";case NO_SHOW->"Неявка";};}
    protected void refresh() {
        if (date.getValue() == null) return;
        Display mode = display.getValue();
        LocalDate first = mode == Display.DAY ? selectedDate() : selectedDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate last = first.plusDays(mode == Display.DAY ? 1 : 7);
        var dateFormat = java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy");
        var timeFormat = java.time.format.DateTimeFormatter.ofPattern("HH:mm");
        period.setText(first.format(dateFormat) + (mode == Display.DAY ? "" : " – " + last.minusDays(1).format(dateFormat)));
        var result = service.search(staff && doctor.getValue()!=null ? doctor.getValue().id() : null,
                staff && patient.getValue()!=null ? patient.getValue().id() : null, null, status.getValue(),
                first.atStartOfDay(ZONE).toInstant(), last.atStartOfDay(ZONE).toInstant(), page, SIZE, "startAt", false);
        grid.setItems(result.getContent());
        pageState(result);
        grid.setVisible(mode == Display.LIST);
        week.setVisible(mode != Display.LIST);
        week.removeAll();
        if (mode == Display.LIST) return;
        if (result.isEmpty()) week.add(new Span("За вибраний період прийомів немає."));
        for (var appointment : result) {
            var heading = new Span(appointment.localStart().format(dateFormat) + " · "
                    + appointment.localStart().format(timeFormat) + " – "
                    + appointment.endAt().atZone(ZONE).format(timeFormat));
            var statusText = new Span(label(appointment.status()));
            statusText.addClassName("mc-status");
            statusText.getElement().setAttribute("data-status", appointment.status().name());
            var card = new VerticalLayout(heading, new Span(appointment.patientName()),
                    new Span(appointment.doctorName()), new Span(appointment.serviceName()), statusText, appointmentMenu(appointment));
            card.addClassName("mc-module");
            week.add(card);
        }
    }
    private Component appointmentMenu(AppointmentService.Info appointment) {
        var buttons = actions(appointment).getChildren().map(Button.class::cast).toArray(Button[]::new);
        return buttons.length == 0 ? new Span() : Ui.actions(buttons);
    }

    private HorizontalLayout actions(AppointmentService.Info a){var row=new HorizontalLayout();row.setSpacing(false);row.addClassName("mc-row-actions");
        if(staff&&a.status()==AppointmentStatus.SCHEDULED){row.add(new Button("Перенести",e->reschedule(a)),new Button("Прибув",e->fail(()->{service.arrive(a.id());updated("Прибуття підтверджено");})));if(!Instant.now().isBefore(a.endAt()))row.add(new Button("Неявка",e->fail(()->{service.noShow(a.id());updated("Неявку зафіксовано");})));}
        if(staff&&(a.status()==AppointmentStatus.SCHEDULED||a.status()==AppointmentStatus.ARRIVED))row.add(new Button("Скасувати",e->cancel(a)));
        if(!staff&&a.status()==AppointmentStatus.ARRIVED)row.add(new Button("Почати консультацію",e->fail(()->{service.start(a.id());updated("Консультацію розпочато");})));
        if(!staff&&a.status()==AppointmentStatus.IN_PROGRESS)row.add(new Button("Завершити консультацію",e->complete(a)));
        if(!staff&&a.status()==AppointmentStatus.COMPLETED)row.add(new Button("Медичний запис",e->fail(()->MedicalRecordDetails.open(medicalRecords.byAppointment(a.id())))));return row;}
    private void booking(){var d=Ui.dialog();d.setHeaderTitle("Запис на прийом");var p=new ComboBox<PatientResponse>("Пацієнт");configurePatient(p);var doc=new ComboBox<DoctorScheduleService.DoctorChoice>("Лікар");configureDoctor(doc);var offering=new ComboBox<AppointmentService.ServiceChoice>("Послуга");offering.setItemLabelGenerator(AppointmentService.ServiceChoice::name);
        var day=Ui.picker("Дата");day.setValue(selectedDate());var slot=new ComboBox<LocalDateTime>("Доступний час");slot.setItemLabelGenerator(Ui::time);var summary=new Span();var error=new Span();error.addClassName("mc-field-error");var notes=new TextArea("Адміністративна примітка");
        p.addValueChangeListener(e->{slot.clear();slot.setItems(List.of());summary.setText("");});
        day.addValueChangeListener(e->{slot.clear();slot.setItems(List.of());summary.setText("");});
        offering.addValueChangeListener(e->{slot.clear();slot.setItems(List.of());summary.setText("");});
        doc.addValueChangeListener(e->{offering.clear();offering.setItems(e.getValue()==null?List.of():service.availableServices(e.getValue().id()));slot.clear();slot.setItems(List.of());summary.setText("");});
        var lookup=new Button("Знайти доступний час",e->{try{if(p.getValue()==null||doc.getValue()==null||offering.getValue()==null)throw new IllegalArgumentException();var r=service.availability(doc.getValue().id(),offering.getValue().id(),p.getValue().id(),day.getValue());slot.setItems(r.slots());summary.setText("Вартість: "+r.price()+" · Тривалість: "+r.durationMinutes()+" хв. Час не зарезервовано.");error.setText("");}catch(ManagementException ex){error.setText(ex.getMessage());}catch(IllegalArgumentException ex){error.setText("Оберіть пацієнта, лікаря, послугу і дату");}});
        d.add(Ui.form(p,doc,offering,day,lookup,summary,slot,notes,error));d.getFooter().add(new Button("Закрити",e->d.close()),new Button("Записати",e->{try{if(p.getValue()==null||doc.getValue()==null||offering.getValue()==null)throw new IllegalArgumentException();service.create(new AppointmentService.Create(p.getValue().id(),doc.getValue().id(),offering.getValue().id(),slot.getValue(),notes.getValue()));d.close();updated("Прийом записано");}catch(ManagementException ex){error.setText(ex.getMessage());}catch(jakarta.validation.ConstraintViolationException|IllegalArgumentException ex){error.setText("Перевірте дані прийому");}}));d.open();}
    private void reschedule(AppointmentService.Info a){var d=Ui.dialog();d.setHeaderTitle("Перенесення прийому");var day=Ui.picker("Нова дата");day.setValue(a.localStart().toLocalDate());var slot=new ComboBox<LocalDateTime>("Доступний час");slot.setItemLabelGenerator(Ui::time);var error=new Span();error.addClassName("mc-field-error");
        day.addValueChangeListener(e->{slot.clear();slot.setItems(List.of());});
        d.add(Ui.form(day,new Button("Знайти доступний час",e->{try{var r=service.rescheduleAvailability(a.id(),day.getValue());slot.setItems(r.slots());error.setText("Доступність попередня; тривалість і ціна прийому зберігаються.");}catch(ManagementException ex){error.setText(ex.getMessage());}catch(IllegalArgumentException ex){error.setText("Оберіть дату");}}),slot,error));d.getFooter().add(new Button("Закрити",e->d.close()),new Button("Перенести",e->{try{service.reschedule(a.id(),new AppointmentService.Reschedule(slot.getValue()));d.close();updated("Прийом перенесено");}catch(ManagementException ex){error.setText(ex.getMessage());}catch(jakarta.validation.ConstraintViolationException|IllegalArgumentException ex){error.setText("Оберіть час");}}));d.open();}
    private void cancel(AppointmentService.Info a){var d=Ui.dialog();d.setHeaderTitle("Скасування прийому");var reason=new TextArea("Причина скасування");var error=new Span();error.addClassName("mc-field-error");d.add(reason,error);d.getFooter().add(new Button("Закрити",e->d.close()),new Button("Скасувати прийом",e->{try{service.cancel(a.id(),new AppointmentService.Cancel(reason.getValue()));d.close();updated("Прийом скасовано");}catch(ManagementException ex){error.setText(ex.getMessage());}catch(jakarta.validation.ConstraintViolationException|IllegalArgumentException ex){error.setText("Вкажіть причину скасування");}}));d.open();}
    private void complete(AppointmentService.Info a){
        var d=Ui.dialog();d.setHeaderTitle("Завершення консультації");
        var complaints=new TextArea("Скарги");complaints.setMaxLength(10000);var anamnesis=new TextArea("Анамнез");anamnesis.setMaxLength(20000);
        var examination=new TextArea("Результати обстеження");examination.setMaxLength(20000);examination.setRequiredIndicatorVisible(true);
        var diagnosis=new TextArea("Діагноз");diagnosis.setMaxLength(10000);var recommendations=new TextArea("Рекомендації");recommendations.setMaxLength(20000);var notes=new TextArea("Додаткові примітки");notes.setMaxLength(10000);
        var error=new Span();error.addClassName("mc-field-error");var fields=Ui.form(complaints,anamnesis,examination,diagnosis,recommendations,notes,error);fields.setWidth("min(90vw, 650px)");d.add(fields);
        d.getFooter().add(new Button("Закрити",e->d.close()),new Button("Завершити",e->{
            if(examination.getValue().isBlank()){error.setText("Вкажіть результати обстеження");return;}
            var confirmation=new com.vaadin.flow.component.confirmdialog.ConfirmDialog();confirmation.setHeader("Завершити консультацію?");confirmation.setText("Запис буде доступний лише для читання.");confirmation.setCancelable(true);confirmation.setCancelText("Повернутися");confirmation.setConfirmText("Підтвердити");
            confirmation.addConfirmListener(event->{try{var r=medicalRecords.complete(a.id(),new MedicalRecordService.Complete(complaints.getValue(),anamnesis.getValue(),examination.getValue(),diagnosis.getValue(),recommendations.getValue(),notes.getValue()));d.close();updated("Консультацію завершено");MedicalRecordDetails.open(r);}catch(ManagementException ex){error.setText(ex.getMessage());}catch(jakarta.validation.ConstraintViolationException|IllegalArgumentException ex){error.setText("Перевірте дані медичного запису");}});confirmation.open();
        }));d.open();
    }

}

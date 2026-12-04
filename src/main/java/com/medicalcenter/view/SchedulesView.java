package com.medicalcenter.view;

import com.medicalcenter.management.*;
import com.medicalcenter.enums.UserRole;
import com.medicalcenter.security.CurrentUserService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.timepicker.TimePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.orderedlayout.*;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import java.time.*;
import java.time.format.TextStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;

@Route(value="schedules",layout=MainLayout.class) @RolesAllowed({"ADMIN","RECEPTIONIST","DOCTOR"})
public class SchedulesView extends ManagementPage<DoctorScheduleService.Info> {
    private final DoctorScheduleService schedules; private final boolean admin; private final Long ownDoctor;
    private final ComboBox<DoctorScheduleService.DoctorChoice> doctor=new ComboBox<>("Лікар");
    private final DatePicker date=Ui.picker("Дата"); private final HorizontalLayout week=new HorizontalLayout();
    private final Grid<DoctorScheduleService.Info> grid=Ui.grid(DoctorScheduleService.Info.class,false);
    public SchedulesView(DoctorScheduleService schedules,CurrentUserService current) {
        super("Графіки роботи");this.schedules=schedules;var user=current.requireCurrent();admin=user.role()==UserRole.ADMIN;ownDoctor=user.role()==UserRole.DOCTOR?user.doctorId():null;
        date.setValue(LocalDate.now(DoctorScheduleService.CLINIC_ZONE));date.addValueChangeListener(e->refresh());
        var filters=new HorizontalLayout();
        if(user.role()!=UserRole.DOCTOR) {
            doctor.setItemLabelGenerator(DoctorScheduleService.DoctorChoice::label);
            doctor.setItems(q->schedules.doctors(q.getFilter().orElse(null),q.getPage(),Math.min(100,q.getPageSize())).stream());
            doctor.addValueChangeListener(e->refresh());filters.add(doctor);
        } else filters.add(new Span("Власний графік"));
        filters.add(date,new Button("Попередній тиждень",e->date.setValue(selectedDate().minusWeeks(1))),new Button("Наступний тиждень",e->date.setValue(selectedDate().plusWeeks(1))),new Button("Сьогодні",e->date.setValue(LocalDate.now(DoctorScheduleService.CLINIC_ZONE))));
        if(admin)filters.add(new Button("Додати інтервал",e->form(null)));
        filters.setAlignItems(Alignment.END);filters.getStyle().set("flex-wrap","wrap");week.setWidthFull();week.getStyle().set("overflow-x","auto");
        grid.addColumn(r->Ui.date(r.workDate())).setHeader("Дата").setWidth("165px").setAutoWidth(false).setFlexGrow(0);grid.addColumn(r->Ui.time(r.startTime())).setHeader("Початок").setWidth("165px").setAutoWidth(false).setFlexGrow(0);grid.addColumn(r->Ui.time(r.endTime())).setHeader("Завершення").setWidth("135px").setAutoWidth(false).setFlexGrow(0);
        if(admin)grid.addComponentColumn(s->Ui.actions(new Button("Редагувати",e->form(s)),new Button("Видалити",e->confirm("Видалити робочий інтервал?",()->{schedules.delete(s.id());updated("Інтервал видалено");})) )).setHeader("").setWidth("96px").setAutoWidth(false).setFlexGrow(0).setFrozenToEnd(true);
        grid.setAllRowsVisible(true);add(filters,week,grid);refresh();
    }
    private LocalDate selectedDate(){return date.getValue()==null?LocalDate.now(DoctorScheduleService.CLINIC_ZONE):date.getValue();}
    private Long selectedDoctor(){return ownDoctor!=null?ownDoctor:doctor.getValue()==null?null:doctor.getValue().id();}
    protected void refresh() {
        if(date.getValue()==null)return;Long id=selectedDoctor();
        week.removeAll();if(id==null){grid.setItems(java.util.List.of());week.add(new Span("Оберіть лікаря"));return;}
        var monday=date.getValue().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));var rows=schedules.list(id,monday,monday.plusDays(6));grid.setItems(rows);
        for(int i=0;i<7;i++) {var day=monday.plusDays(i);var column=new VerticalLayout();column.setPadding(true);column.setMinWidth("125px");column.addClassName("mc-schedule-day");
            column.add(new Span(day.getDayOfWeek().getDisplayName(TextStyle.FULL,new Locale.Builder().setLanguage("uk").build())),new Span(day.toString()));
            rows.stream().filter(s->s.workDate().equals(day)).forEach(s->column.add(new Span(s.startTime()+" – "+s.endTime())));week.add(column);}
    }
    private void form(DoctorScheduleService.Info value) {
        var dialog=Ui.dialog();dialog.setHeaderTitle(value==null?"Новий робочий інтервал":"Редагування інтервалу");
        var day=Ui.picker("Дата");day.setValue(value==null?date.getValue():value.workDate());var start=new TimePicker("Початок");var end=new TimePicker("Завершення");start.setStep(Duration.ofSeconds(1));end.setStep(Duration.ofSeconds(1));
        if(value!=null){start.setValue(value.startTime());end.setValue(value.endTime());}
        var error=new Span();error.addClassName("mc-field-error");dialog.add(Ui.form(day,start,end,error));dialog.getFooter().add(new Button("Скасувати",e->dialog.close()),new Button("Зберегти",e->{try {
            Long id=value==null?selectedDoctor():value.doctorId();var input=new DoctorScheduleService.Input(id,day.getValue(),start.getValue(),end.getValue());
            if(value==null)schedules.create(input);else schedules.update(value.id(),input);dialog.close();date.setValue(input.workDate());updated("Графік збережено");
        } catch(ManagementException ex) {error.setText(ex.getMessage());} catch(jakarta.validation.ConstraintViolationException | IllegalArgumentException ex) {error.setText("Перевірте дату та час інтервалу");}}));dialog.open();
    }
}

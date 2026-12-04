package com.medicalcenter.view;

import com.medicalcenter.enums.Gender;
import com.medicalcenter.patient.*;
import com.medicalcenter.management.VisitHistoryService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.*;
import com.vaadin.flow.component.textfield.*;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import java.time.LocalDate;
import java.time.ZoneId;

@Route(value="patients", layout=MainLayout.class)
@RolesAllowed({"ADMIN", "RECEPTIONIST"})
public class PatientsView extends VerticalLayout {
    private final PatientService service;
    private final VisitHistoryService visits;
    private final Grid<PatientResponse> grid = Ui.grid(PatientResponse.class, false);
    private final TextField lastName = new TextField("Прізвище");
    private final TextField card = new TextField("Номер картки");
    private final ComboBox<String> status = new ComboBox<>("Стан");
    private final Span pageLabel = new Span();
    private final Button previous = new Button("Попередня");
    private final Button next = new Button("Наступна");
    private int page;
    private static final int SIZE=20;

    public PatientsView(PatientService service,VisitHistoryService visits) {
        this.service=service; this.visits=visits; setWidthFull();
        addClassName("mc-page");
        var title = Ui.heading("Пацієнти");
        status.setItems("Активні", "Архівовані", "Усі"); status.setValue("Активні");
        var search = new Button("Знайти", e -> { page=0; refresh(); });
        var add = new Button("Додати пацієнта", e -> form(null));
        add.addThemeVariants(ButtonVariant.PRIMARY);
        var heading = new HorizontalLayout(title, add);
        heading.setAlignItems(Alignment.CENTER);
        heading.addClassName("mc-page-toolbar");
        var filters = new HorizontalLayout(lastName, card, status, search); filters.setAlignItems(Alignment.END); filters.addClassName("mc-filter-bar");
        lastName.setPrefixComponent(VaadinIcon.SEARCH.create());
        grid.addComponentColumn(this::patientCell).setHeader("Пацієнт / картка")
                .setWidth("245px").setAutoWidth(false).setFlexGrow(2);
        grid.addComponentColumn(p -> Ui.stateBadge(p.active(), "Активний", "Архівований")).setHeader("Стан").setWidth("145px").setFlexGrow(0);
        grid.addColumn(p -> Ui.date(p.birthDate())).setHeader("Дата народження")
                .setWidth("160px").setFlexGrow(0);
        grid.addColumn(p -> Ui.number(p.age())).setHeader("Вік").setWidth("85px").setFlexGrow(0);
        grid.addColumn(PatientResponse::phone).setHeader("Телефон").setWidth("155px").setFlexGrow(1);
        grid.addComponentColumn(this::actions).setHeader("").setWidth("96px").setAutoWidth(false).setFlexGrow(0).setFrozenToEnd(true);
        grid.setWidthFull(); grid.setAllRowsVisible(true);
        previous.addClickListener(e -> { if(page>0) { page--; refresh(); } }); next.addClickListener(e -> { page++; refresh(); });
        var pages = Ui.pagination(previous,pageLabel,next); pages.setAlignItems(Alignment.CENTER);
        grid.setEmptyStateText("Пацієнтів не знайдено");
        var table = new Div(filters, grid, pages);
        table.addClassName("mc-table-panel");
        add(heading, table);
        refresh();
    }
    private Div patientCell(PatientResponse patient) {
        var name = new Span(patient.lastName() + " " + patient.firstName()
                + (patient.middleName() == null ? "" : " " + patient.middleName()));
        var number = new Span(patient.cardNumber());
        number.addClassName("mc-secondary-text");
        var cell = new Div(name, number);
        cell.addClassName("mc-patient-cell");
        return cell;
    }

    private void refresh() {
        Boolean active = switch(status.getValue()) { case "Активні" -> true; case "Архівовані" -> false; default -> null; };
        var result=service.search(card.getValue(),lastName.getValue(),active,page,SIZE,"lastName",false);
        grid.setItems(result.getContent());
        pageLabel.setText("Сторінка " + (page+1) + " з " + Math.max(1,result.getTotalPages()));
        previous.setEnabled(page>0); next.setEnabled(result.hasNext());
    }
    private com.vaadin.flow.component.Component actions(PatientResponse p) {
        var detail = new Button("Деталі", e -> details(p));
        var edit = new Button("Редагувати", e -> form(p));
        var state = new Button(p.active()?"Архівувати":"Відновити", e -> {
            if (p.active()) {
                var confirm = new ConfirmDialog(); confirm.setHeader("Архівувати пацієнта?");
                confirm.setText("Історія відвідувань і медичних записів залишиться збереженою.");
                confirm.setCancelable(true); confirm.setCancelText("Скасувати"); confirm.setConfirmText("Архівувати");
                confirm.addConfirmListener(event -> { service.archive(p.id()); Notification.show("Пацієнта архівовано"); refresh(); }); confirm.open();
            } else { service.restore(p.id()); Notification.show("Пацієнта відновлено"); refresh(); }
        });
        var history=new Button("Історія відвідувань", e -> history(p));
        return Ui.actions(detail, edit, history, state);
    }
    private void history(PatientResponse p) {
        var d=Ui.dialog();d.setHeaderTitle("Історія відвідувань");var grid=Ui.grid(VisitHistoryService.Info.class,false);
        grid.addColumn(r->Ui.dateTime(r.startAt())).setHeader("Дата").setWidth("165px").setAutoWidth(false).setFlexGrow(0);
        grid.addColumn(VisitHistoryService.Info::doctorName).setHeader("Лікар").setWidth("190px").setAutoWidth(false).setFlexGrow(1);grid.addColumn(VisitHistoryService.Info::serviceName).setHeader("Послуга").setWidth("190px").setAutoWidth(false).setFlexGrow(1);
        grid.addColumn(r->switch(r.status()){case SCHEDULED->"Заплановано";case ARRIVED->"Прибув";case IN_PROGRESS->"На консультації";case COMPLETED->"Завершено";case CANCELLED->"Скасовано";case NO_SHOW->"Неявка";}).setHeader("Статус").setWidth("165px").setAutoWidth(false).setFlexGrow(0);
        grid.addColumn(r->Ui.money(r.priceAtBooking())).setHeader("Вартість").setWidth("155px").setAutoWidth(false).setFlexGrow(0);grid.addColumn(r->r.hasMedicalRecord()?"Так":"Ні").setHeader("Є медичний запис").setWidth("180px").setAutoWidth(false).setFlexGrow(0);grid.setWidthFull();grid.setAllRowsVisible(true);
        int[] index={0};var previous=new Button("Попередня");var next=new Button("Наступна");var label=new Span();Runnable load=()->{var result=visits.list(p.id(),index[0],20);grid.setItems(result.getContent());label.setText("Сторінка "+(index[0]+1)+" з "+Math.max(1,result.getTotalPages()));previous.setEnabled(index[0]>0);next.setEnabled(result.hasNext());};
        previous.addClickListener(e->{if(index[0]>0){index[0]--;load.run();}});next.addClickListener(e->{index[0]++;load.run();});load.run();d.add(new Span(p.lastName()+" "+p.firstName()),grid,Ui.pagination(previous,label,next));d.getFooter().add(new Button("Закрити",e->d.close()));d.open();
    }
    private void details(PatientResponse p) {
        var dialog=Ui.dialog(); dialog.setHeaderTitle("Інформація про пацієнта");
        var content=new VerticalLayout(new Span("Картка: " + p.cardNumber()),new Span("ПІБ: " + p.lastName()+" "+p.firstName()+" "+safe(p.middleName())),
                new Span("Дата народження: " + Ui.date(p.birthDate())), new Span("Стать: " + genderLabel(p.gender())),
                new Span("Телефон: " + p.phone()),new Span("Ел. пошта: " + safe(p.email())),new Span("Адреса: " + safe(p.address())));
        dialog.add(content); dialog.getFooter().add(new Button("Закрити", e -> dialog.close())); dialog.open();
    }
    private static String safe(String value) { return value==null?"":value; }
    private static String genderLabel(Gender g) { if(g==null)return "Не вказано"; return switch(g) { case FEMALE -> "Жіноча"; case MALE -> "Чоловіча"; case OTHER -> "Інша"; }; }
    private static class FormData {
        String card="", last="", first="", middle="", phone="", email="", address="";
        LocalDate birth; Gender gender;
    }
    private void form(PatientResponse p) {
        var dialog=Ui.dialog(); dialog.setHeaderTitle(p==null?"Новий пацієнт":"Редагування пацієнта");
        var number=new TextField("Номер картки"); number.setMaxLength(24);
        var last=new TextField("Прізвище"); last.setMaxLength(100);
        var first=new TextField("Ім’я"); first.setMaxLength(100);
        var middle=new TextField("По батькові"); middle.setMaxLength(100);
        var birth=Ui.picker("Дата народження"); birth.setMax(LocalDate.now(ZoneId.of("Europe/Kyiv")));
        var gender=new ComboBox<Gender>("Стать"); gender.setItems(Gender.values()); gender.setItemLabelGenerator(PatientsView::genderLabel);
        var phone=new TextField("Телефон"); phone.setMaxLength(20);
        var email=new EmailField("Ел. пошта"); email.setMaxLength(254);
        var address=new TextField("Адреса"); address.setMaxLength(255);
        var data=new FormData();
        if(p!=null) { data.card=p.cardNumber(); data.last=p.lastName(); data.first=p.firstName(); data.middle=safe(p.middleName()); data.birth=p.birthDate(); data.gender=p.gender(); data.phone=p.phone(); data.email=safe(p.email()); data.address=safe(p.address()); }
        Binder<FormData> binder=new Binder<>();
        binder.forField(number).asRequired("Вкажіть номер картки").bind(d->d.card,(d,v)->d.card=v);
        binder.forField(last).asRequired("Вкажіть прізвище").bind(d->d.last,(d,v)->d.last=v);
        binder.forField(first).asRequired("Вкажіть ім’я").bind(d->d.first,(d,v)->d.first=v);
        binder.forField(middle).bind(d->d.middle,(d,v)->d.middle=v);
        binder.forField(birth).asRequired("Вкажіть дату народження").withValidator(v->v==null || !v.isAfter(LocalDate.now(ZoneId.of("Europe/Kyiv"))),"Дата не може бути в майбутньому").bind(d->d.birth,(d,v)->d.birth=v);
        binder.forField(gender).bind(d->d.gender,(d,v)->d.gender=v);
        binder.forField(phone).asRequired("Вкажіть телефон").bind(d->d.phone,(d,v)->d.phone=v);
        binder.forField(email).bind(d->d.email,(d,v)->d.email=v);
        binder.forField(address).bind(d->d.address,(d,v)->d.address=v);
        binder.readBean(data);
        var fields = Ui.form(section("Картка та особисті дані"), number, birth, last, first, middle, gender,
                section("Контактні дані"), phone, email, address);
        fields.setColspan(address, 2);
        dialog.add(fields);
        var save=new Button("Зберегти", e -> {
            if (!binder.writeBeanIfValid(data)) {
                showFormError("Перевірте позначені поля форми");
                return;
            }
            var input=new PatientInput(data.card,data.last,data.first,blankNull(data.middle),data.birth,data.gender,data.phone,blankNull(data.email),blankNull(data.address));
            try {
                if(p==null) service.register(input); else service.update(p.id(),input);
                dialog.close(); Notification.show("Дані пацієнта збережено"); refresh();
            } catch(DuplicateCardException ex) { number.setInvalid(true); number.setErrorMessage(ex.getMessage()); }
              catch(jakarta.validation.ConstraintViolationException ex) { showFormError("Перевірте введені дані"); }
        });
        save.addThemeVariants(ButtonVariant.PRIMARY);
        dialog.getFooter().add(new Button("Скасувати", e -> dialog.close()),save); dialog.open();
    }
    private static Span section(String title) {
        var heading = new Span(title);
        heading.addClassName("mc-form-section");
        return heading;
    }

    private static void showFormError(String message) {
        Notification.show(message).addThemeVariants(NotificationVariant.ERROR);
    }

    private static String blankNull(String value) { return value==null || value.isBlank()?null:value; }
}

package com.medicalcenter.view;

import com.medicalcenter.management.*;
import com.medicalcenter.security.CurrentUserService;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.*;
import com.vaadin.flow.component.tabs.*;
import com.vaadin.flow.component.textfield.*;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;

@Route(value="doctors",layout=MainLayout.class) @RolesAllowed({"ADMIN","RECEPTIONIST"})
public class DoctorsView extends ManagementPage<DoctorManagementService.Info> {
    private final DoctorManagementService doctors; private final SpecialtyService specialties; private final UserManagementService users;
    private final MedicalServiceManagementService services; private final DoctorServiceManagementService links; private final boolean admin;
    private final TextField search=new TextField("Прізвище");private final ComboBox<SpecialtyService.Info> specialtyFilter=new ComboBox<>("Спеціальність");
    private final ComboBox<String> status=new ComboBox<>("Стан");private final Grid<DoctorManagementService.Info> grid=Ui.grid(DoctorManagementService.Info.class,false);
    public DoctorsView(DoctorManagementService doctors,SpecialtyService specialties,UserManagementService users,MedicalServiceManagementService services,DoctorServiceManagementService links,CurrentUserService current) {
        super("Лікарі");this.doctors=doctors;this.specialties=specialties;this.users=users;this.services=services;this.links=links;admin=current.hasRole("ADMIN");
        setupSpecialties(specialtyFilter);specialtyFilter.setClearButtonVisible(true);status.setItems("Активні","Неактивні","Усі");status.setValue("Активні"); if(!admin) status.setEnabled(false);
        var filters=new HorizontalLayout(search,specialtyFilter,status,new Button("Знайти",e->{page=0;refresh();}));filters.setAlignItems(Alignment.END);filters.getStyle().set("flex-wrap","wrap");
        if(admin)filters.add(new Button("Додати лікаря",e->form(null)));
        grid.addColumn(x->x.lastName()+" "+x.firstName()).setHeader("ПІБ").setWidth("190px").setAutoWidth(false).setFlexGrow(1);grid.addColumn(DoctorManagementService.Info::specialty).setHeader("Спеціальність").setWidth("190px").setAutoWidth(false).setFlexGrow(1);
        grid.addComponentColumn(x -> Ui.stateBadge(x.active(), "Активний", "Неактивний")).setHeader("Стан").setWidth("145px").setAutoWidth(false).setFlexGrow(0);
        grid.addComponentColumn(this::actions).setHeader("").setWidth("96px").setAutoWidth(false).setFlexGrow(0).setFrozenToEnd(true);grid.setAllRowsVisible(true);add(filters,grid,paging());refresh();
    }
    private void setupSpecialties(ComboBox<SpecialtyService.Info> combo) {
        combo.setItemLabelGenerator(SpecialtyService.Info::name);
        combo.setItems(q->specialties.search(q.getFilter().orElse(null),q.getPage(),Math.min(100,q.getPageSize()),"name",false).stream());
    }
    protected void refresh(){Boolean active=switch(status.getValue()){case "Активні"->true;case "Неактивні"->false;default->null;};var sp=specialtyFilter.getValue();var result=doctors.search(search.getValue(),sp==null?null:sp.id(),active,page,SIZE,"lastName",false);grid.setItems(result.getContent());pageState(result);}
    private Component actions(DoctorManagementService.Info d) {
        var buttons=new HorizontalLayout(new Button("Деталі",e->details(d)));
        if(admin){buttons.add(new Button("Редагувати",e->form(d)));buttons.add(new Button(d.active()?"Деактивувати":"Активувати",e->confirm(d.futureAppointments()?"У лікаря є майбутні прийоми. Змінити стан?":"Змінити стан лікаря?",()->{doctors.setActive(d.id(),!d.active());updated("Стан лікаря змінено");})));}
        return Ui.actions(buttons.getChildren().map(Button.class::cast).toArray(Button[]::new));
    }
    private void form(DoctorManagementService.Info d) {
        var dialog=Ui.dialog();dialog.setHeaderTitle(d==null?"Новий лікар":"Редагування лікаря");
        var account=new ComboBox<UserManagementService.UserInfo>("Обліковий запис лікаря");account.setItemLabelGenerator(UserManagementService.UserInfo::username);
        if(d==null) account.setItems(q->users.eligibleDoctors(q.getFilter().orElse(null),q.getPage(),Math.min(100,q.getPageSize())).stream());
        var sp=new ComboBox<SpecialtyService.Info>("Спеціальність");setupSpecialties(sp);
        var last=new TextField("Прізвище");last.setMaxLength(100);var first=new TextField("Ім’я");first.setMaxLength(100);
        var middle=new TextField("По батькові");middle.setMaxLength(100);var phone=new TextField("Телефон");phone.setMaxLength(20);var email=new EmailField("Ел. пошта");email.setMaxLength(254);
        var hire=Ui.picker("Дата прийняття");var qualification=new TextArea("Кваліфікація");
        if(d!=null){sp.setValue(new SpecialtyService.Info(d.specialtyId(),d.specialty(),null));last.setValue(d.lastName());first.setValue(d.firstName());middle.setValue(nvl(d.middleName()));phone.setValue(nvl(d.phone()));email.setValue(nvl(d.email()));hire.setValue(d.hireDate());qualification.setValue(nvl(d.qualification()));}
        var fields=d==null ? Ui.form(account,sp,last,first,middle,phone,email,hire,qualification)
                : Ui.form(sp,last,first,middle,phone,email,hire,qualification);
        dialog.add(fields);
        dialog.getFooter().add(new Button("Скасувати",e->dialog.close()),new Button("Зберегти",e->fail(()->{
            if(sp.getValue()==null || (d==null && account.getValue()==null))throw new IllegalArgumentException("Оберіть дані");
            if(d==null)doctors.create(new DoctorManagementService.Create(account.getValue().id(),sp.getValue().id(),last.getValue(),first.getValue(),empty(middle.getValue()),empty(phone.getValue()),empty(email.getValue()),hire.getValue(),empty(qualification.getValue())));
            else doctors.update(d.id(),new DoctorManagementService.Edit(sp.getValue().id(),last.getValue(),first.getValue(),empty(middle.getValue()),empty(phone.getValue()),empty(email.getValue()),hire.getValue(),empty(qualification.getValue())));
            dialog.close();updated("Профіль лікаря збережено");
        })));dialog.open();
    }
    private void details(DoctorManagementService.Info d) {
        var dialog=Ui.dialog();dialog.setHeaderTitle("Профіль лікаря");var content=new VerticalLayout();
        Runnable showProfile=()->{content.removeAll();content.add(new Span(d.lastName()+" "+d.firstName()+" "+nvl(d.middleName())),new Span("Спеціальність: "+d.specialty()),new Span("Телефон: "+nvl(d.phone())),new Span("Ел. пошта: "+nvl(d.email())),new Span("Дата прийняття: "+d.hireDate()),new Span("Кваліфікація: "+nvl(d.qualification())));if(admin){content.add(new Span("Обліковий запис: "+d.username()));if(d.futureAppointments())content.add(new Span("У лікаря є майбутні прийоми."));}};
        showProfile.run();
        if (admin) {
            var profile = new Tab("Профіль");
            var assigned = new Tab("Медичні послуги");
            var tabs = new Tabs(profile, assigned);
            Runnable showServices=()->{content.removeAll();var list=new VerticalLayout();var label=new Span();var index=new int[]{0};var prev=new Button("Попередня");var next=new Button("Наступна");
                Runnable reload=()->{list.removeAll();var result=links.list(d.id(),index[0],SIZE);for(var link:result){var row=new HorizontalLayout(new Span(link.serviceName()+" · "+(link.active()?"активна":"неактивна")),new Button(link.active()?"Деактивувати":"Активувати",e->confirm("Змінити стан призначення?",()->{links.setActive(d.id(),link.serviceId(),!link.active());detailsRefresh(dialog);})));list.add(row);}label.setText("Сторінка "+(index[0]+1)+" з "+Math.max(1,result.getTotalPages()));prev.setEnabled(index[0]>0);next.setEnabled(result.hasNext());};
                prev.addClickListener(e->{if(index[0]>0){index[0]--;reload.run();}});next.addClickListener(e->{index[0]++;reload.run();});
                var service=new ComboBox<MedicalServiceManagementService.Info>("Медична послуга");service.setItemLabelGenerator(MedicalServiceManagementService.Info::name);service.setItems(q->services.search(q.getFilter().orElse(null),null,q.getPage(),Math.min(100,q.getPageSize()),"name",false).stream());
                content.add(service,new Button("Призначити послугу",e->fail(()->{if(service.getValue()==null)throw new IllegalArgumentException("Оберіть послугу");links.assign(d.id(),service.getValue().id());reload.run();})),list,Ui.pagination(prev,label,next));reload.run();};
            tabs.addSelectedChangeListener(e -> {
                if (tabs.getSelectedTab() == profile) showProfile.run();
                else showServices.run();
            });
            dialog.add(tabs);
        }
        dialog.add(content);
        dialog.getFooter().add(new Button("Закрити", e -> dialog.close()));
        dialog.open();
    }
    private void detailsRefresh(Dialog d){d.close();refresh();}
    private static String nvl(String s){return s==null?"":s;}private static String empty(String s){return s==null||s.isBlank()?null:s;}
}

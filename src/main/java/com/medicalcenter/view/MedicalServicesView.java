package com.medicalcenter.view;

import com.medicalcenter.management.MedicalServiceManagementService;
import com.medicalcenter.security.CurrentUserService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.orderedlayout.*;
import com.vaadin.flow.component.textfield.*;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import java.math.BigDecimal;

@Route(value="services",layout=MainLayout.class) @RolesAllowed({"ADMIN","RECEPTIONIST"})
public class MedicalServicesView extends ManagementPage<MedicalServiceManagementService.Info> {
    private final MedicalServiceManagementService service; private final boolean admin; private final TextField search=new TextField("Назва");
    private final ComboBox<String> status=new ComboBox<>("Стан"); private final Grid<MedicalServiceManagementService.Info> grid=Ui.grid(MedicalServiceManagementService.Info.class,false);
    public MedicalServicesView(MedicalServiceManagementService service,CurrentUserService current) {
        super("Медичні послуги");this.service=service;admin=current.hasRole("ADMIN");status.setItems("Активні","Неактивні","Усі");status.setValue("Активні"); if(!admin) status.setEnabled(false);
        var filters=new HorizontalLayout(search,status,new Button("Знайти",e->{page=0;refresh();}));filters.setAlignItems(Alignment.END);if(admin)filters.add(new Button("Додати послугу",e->form(null)));
        grid.addColumn(MedicalServiceManagementService.Info::name).setHeader("Назва").setWidth("190px").setAutoWidth(false).setFlexGrow(1);grid.addColumn(r->Ui.money(r.price())).setHeader("Вартість").setWidth("155px").setAutoWidth(false).setFlexGrow(0);
        grid.addColumn(r->Ui.number(r.durationMinutes())).setHeader("Хвилини").setWidth("120px").setAutoWidth(false).setFlexGrow(0);grid.addComponentColumn(x -> Ui.stateBadge(x.active(), "Активна", "Неактивна")).setHeader("Стан").setWidth("145px").setAutoWidth(false).setFlexGrow(0);
        if(admin)grid.addComponentColumn(x->Ui.actions(new Button("Редагувати",e->form(x)),new Button(x.active()?"Деактивувати":"Активувати",e->confirm("Змінити стан послуги?",()->{service.setActive(x.id(),!x.active());updated("Стан змінено");})))).setHeader("").setWidth("96px").setAutoWidth(false).setFlexGrow(0).setFrozenToEnd(true);
        grid.setAllRowsVisible(true);add(filters,grid,paging());refresh();
    }
    protected void refresh(){Boolean active=switch(status.getValue()){case "Активні"->true;case "Неактивні"->false;default->null;};var result=service.search(search.getValue(),active,page,SIZE,"name",false);grid.setItems(result.getContent());pageState(result);}
    private void form(MedicalServiceManagementService.Info value) {
        var d=Ui.dialog();d.setHeaderTitle(value==null?"Нова послуга":"Редагування послуги");
        var name=new TextField("Назва");name.setMaxLength(150);var description=new TextArea("Опис");var price=new TextField("Вартість, грн");var duration=new IntegerField("Тривалість, хвилини");
        if(value!=null){name.setValue(value.name());description.setValue(value.description()==null?"":value.description());price.setValue(value.price().toPlainString());duration.setValue(value.durationMinutes());}
        d.add(Ui.form(name,description,price,duration));d.getFooter().add(new Button("Скасувати",e->d.close()),new Button("Зберегти",e->fail(()->{
            var input=new MedicalServiceManagementService.Input(name.getValue(),description.getValue(),new BigDecimal(price.getValue()),duration.getValue());
            if(value==null)service.create(input);else service.update(value.id(),input);d.close();updated("Послугу збережено");
        })));d.open();
    }
}

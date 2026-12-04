package com.medicalcenter.view;

import com.medicalcenter.management.SpecialtyService;
import com.medicalcenter.security.CurrentUserService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.orderedlayout.*;
import com.vaadin.flow.component.textfield.*;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;

@Route(value="specialties",layout=MainLayout.class) @RolesAllowed({"ADMIN","RECEPTIONIST"})
public class SpecialtiesView extends ManagementPage<SpecialtyService.Info> {
    private final SpecialtyService service; private final boolean admin; private final TextField search=new TextField("Назва");
    private final Grid<SpecialtyService.Info> grid=Ui.grid(SpecialtyService.Info.class,false);
    public SpecialtiesView(SpecialtyService service,CurrentUserService current) {
        super("Спеціальності");this.service=service;admin=current.hasRole("ADMIN");
        var find=new Button("Знайти",e->{page=0;refresh();}); var filters=new HorizontalLayout(search,find);filters.setAlignItems(Alignment.END);
        if(admin)filters.add(new Button("Додати спеціальність",e->form(null)));
        grid.addColumn(SpecialtyService.Info::name).setHeader("Назва").setWidth("190px").setAutoWidth(false).setFlexGrow(1);grid.addColumn(SpecialtyService.Info::description).setHeader("Опис").setWidth("190px").setAutoWidth(false).setFlexGrow(1);
        if(admin)grid.addComponentColumn(x->new Button("Редагувати",e->form(x))).setHeader("").setWidth("125px").setAutoWidth(false).setFlexGrow(0).setFrozenToEnd(true);
        grid.setAllRowsVisible(true);add(filters,grid,paging());refresh();
    }
    protected void refresh(){var result=service.search(search.getValue(),page,SIZE,"name",false);grid.setItems(result.getContent());pageState(result);}
    private void form(SpecialtyService.Info value) {
        var dialog=Ui.dialog();dialog.setHeaderTitle(value==null?"Нова спеціальність":"Редагування спеціальності");
        var name=new TextField("Назва");name.setMaxLength(100);name.setRequiredIndicatorVisible(true);var desc=new TextArea("Опис");
        if(value!=null){name.setValue(value.name());desc.setValue(value.description()==null?"":value.description());}
        dialog.add(Ui.form(name,desc));dialog.getFooter().add(new Button("Скасувати",e->dialog.close()),new Button("Зберегти",e->fail(()->{
            var in=new SpecialtyService.Input(name.getValue(),desc.getValue());if(value==null)service.create(in);else service.update(value.id(),in);dialog.close();updated("Спеціальність збережено");
        })));dialog.open();
    }
}

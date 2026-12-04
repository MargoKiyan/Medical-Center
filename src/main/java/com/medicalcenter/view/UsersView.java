package com.medicalcenter.view;

import com.medicalcenter.enums.UserRole;
import com.medicalcenter.management.UserManagementService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.orderedlayout.*;
import com.vaadin.flow.component.textfield.*;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;

@Route(value="users",layout=MainLayout.class) @RolesAllowed("ADMIN")
public class UsersView extends ManagementPage<UserManagementService.UserInfo> {
    private final UserManagementService service; private final TextField search=new TextField("Логін");
    private final ComboBox<UserRole> role=new ComboBox<>("Роль"); private final ComboBox<String> status=new ComboBox<>("Стан");
    private final Grid<UserManagementService.UserInfo> grid=Ui.grid(UserManagementService.UserInfo.class,false);
    public UsersView(UserManagementService service) {
        super("Користувачі");this.service=service;role.setItems(UserRole.values());role.setItemLabelGenerator(UsersView::roleLabel);role.setClearButtonVisible(true);
        status.setItems("Активні","Неактивні","Усі");status.setValue("Усі");
        var filters=new HorizontalLayout(search,role,status,new Button("Знайти",e->{page=0;refresh();}),new Button("Додати користувача",e->create()));filters.setAlignItems(Alignment.END);filters.getStyle().set("flex-wrap","wrap");
        grid.addColumn(UserManagementService.UserInfo::username).setHeader("Логін").setWidth("190px").setAutoWidth(false).setFlexGrow(1);grid.addColumn(x->roleLabel(x.role())).setHeader("Роль").setWidth("150px").setAutoWidth(false).setFlexGrow(0);grid.addComponentColumn(x -> Ui.stateBadge(x.active(), "Активний", "Неактивний")).setHeader("Стан").setWidth("145px").setAutoWidth(false).setFlexGrow(0);
        grid.addComponentColumn(x->Ui.actions(new Button("Змінити роль",e->roleDialog(x)),new Button(x.active()?"Деактивувати":"Активувати",e->confirm("Змінити стан користувача?",()->{service.setActive(x.id(),!x.active());updated("Стан змінено");})))).setHeader("").setWidth("96px").setAutoWidth(false).setFlexGrow(0).setFrozenToEnd(true);
        grid.setAllRowsVisible(true);add(filters,grid,paging());refresh();
    }
    protected void refresh() {Boolean active=switch(status.getValue()){case "Активні"->true;case "Неактивні"->false;default->null;};var result=service.search(search.getValue(),role.getValue(),active,page,SIZE,"username",false);grid.setItems(result.getContent());pageState(result);}
    private void create() {
        var d=Ui.dialog();d.setHeaderTitle("Новий користувач");var name=new TextField("Логін");var password=new PasswordField("Пароль");var selection=new ComboBox<UserRole>("Роль");selection.setItems(UserRole.values());selection.setItemLabelGenerator(UsersView::roleLabel);
        d.add(Ui.form(name,password,selection));d.getFooter().add(new Button("Скасувати",e->d.close()),new Button("Створити",e->fail(()->{
            service.create(new UserManagementService.CreateUser(name.getValue(),password.getValue(),selection.getValue()));password.clear();d.close();updated("Користувача створено");
        })));d.addDetachListener(e->password.clear());d.open();
    }
    private void roleDialog(UserManagementService.UserInfo value) {
        var d=Ui.dialog();d.setHeaderTitle("Змінити роль");var selection=new ComboBox<UserRole>("Роль");selection.setItems(UserRole.values());selection.setItemLabelGenerator(UsersView::roleLabel);selection.setValue(value.role());d.add(selection);
        d.getFooter().add(new Button("Скасувати",e->d.close()),new Button("Зберегти",e->fail(()->{service.changeRole(value.id(),selection.getValue());d.close();updated("Роль змінено");})));d.open();
    }
    private static String roleLabel(UserRole role) { return switch(role) { case ADMIN -> "Адміністратор"; case RECEPTIONIST -> "Реєстратор"; case DOCTOR -> "Лікар"; }; }

}

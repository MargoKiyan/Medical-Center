package com.medicalcenter.view;
import com.medicalcenter.service.CabinetService;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
@Route(value = "reception", layout = MainLayout.class)
@RolesAllowed("RECEPTIONIST")
public class ReceptionistView extends CabinetContent {
    public ReceptionistView(CabinetService service) { super("Кабінет реєстратора", service.receptionistModules()); }
}

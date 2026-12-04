package com.medicalcenter.view;
import com.medicalcenter.service.CabinetService;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
@Route(value = "doctor", layout = MainLayout.class)
@RolesAllowed("DOCTOR")
public class DoctorView extends CabinetContent {
    public DoctorView(CabinetService service) { super("Кабінет лікаря", service.doctorModules()); }
}

package com.medicalcenter.view;

import com.medicalcenter.management.MedicalRecordService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import java.time.ZoneId;

@Route(value="medical-records",layout=MainLayout.class) @RolesAllowed("DOCTOR")
public class MedicalRecordsView extends ManagementPage<MedicalRecordService.Info> {
    private static final ZoneId ZONE=ZoneId.of("Europe/Kyiv");
    private final MedicalRecordService records;private final TextField patientId=new TextField("ID пацієнта");private final DatePicker from=Ui.picker("Від"),to=Ui.picker("До включно");
    private final Grid<MedicalRecordService.Info> grid=Ui.grid(MedicalRecordService.Info.class,false);
    public MedicalRecordsView(MedicalRecordService records){super("Медичні записи");this.records=records;var find=new Button("Знайти",e->fail(()->{page=0;refresh();}));var filters=new HorizontalLayout(patientId,from,to,find);filters.setAlignItems(Alignment.END);filters.getStyle().set("flex-wrap","wrap");
        grid.addColumn(r->Ui.dateTime(r.appointmentStart())).setHeader("Дата прийому").setWidth("175px").setAutoWidth(false).setFlexGrow(0);grid.addColumn(MedicalRecordService.Info::patientName).setHeader("Пацієнт").setWidth("190px").setAutoWidth(false).setFlexGrow(1);grid.addColumn(MedicalRecordService.Info::cardNumber).setHeader("Картка").setWidth("130px").setAutoWidth(false).setFlexGrow(0);grid.addColumn(MedicalRecordService.Info::serviceName).setHeader("Послуга").setWidth("190px").setAutoWidth(false).setFlexGrow(1);grid.addComponentColumn(r -> {
            var view = new Button("Переглянути", e -> MedicalRecordDetails.open(r));
            view.getStyle().set("white-space", "nowrap");
            return view;
        }).setHeader("").setWidth("165px").setAutoWidth(false).setFlexGrow(0).setFrozenToEnd(true);grid.setAllRowsVisible(true);add(filters,grid,paging());refresh();}
    protected void refresh(){Long patient=null;if(!patientId.getValue().isBlank()){try{patient=Long.valueOf(patientId.getValue().strip());if(patient<=0)throw new NumberFormatException();}catch(NumberFormatException e){throw new IllegalArgumentException("Некоректний ID пацієнта");}}
        var result=records.search(patient,from.getValue()==null?null:from.getValue().atStartOfDay(ZONE).toInstant(),to.getValue()==null?null:to.getValue().plusDays(1).atStartOfDay(ZONE).toInstant(),page,SIZE);grid.setItems(result.getContent());pageState(result);}
}

package com.medicalcenter.view;

import com.medicalcenter.management.MedicalRecordService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import java.time.ZoneId;

final class MedicalRecordDetails {
    private MedicalRecordDetails() {}
    static void open(MedicalRecordService.Info record){
        var d=Ui.dialog();d.setHeaderTitle("Медичний запис");var content=new VerticalLayout();content.setWidth("min(90vw, 650px)");
        content.add(new Span("Пацієнт: "+record.patientName()+" · "+record.cardNumber()),new Span("Дата прийому: "+record.appointmentStart().atZone(ZoneId.of("Europe/Kyiv"))),new Span("Послуга: "+record.serviceName()));
        add(content,"Скарги",record.complaints());add(content,"Анамнез",record.anamnesis());add(content,"Результати обстеження",record.examinationResults());add(content,"Діагноз",record.diagnosis());add(content,"Рекомендації",record.recommendations());add(content,"Додаткові примітки",record.notes());
        d.add(content);d.getFooter().add(new Button("Закрити",e->d.close()));d.open();
    }
    private static void add(VerticalLayout content,String label,String value){var field=new TextArea(label);field.setValue(value==null?"":value);field.setReadOnly(true);field.setWidthFull();content.add(field);}
}

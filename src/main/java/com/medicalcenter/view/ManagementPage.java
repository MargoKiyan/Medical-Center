package com.medicalcenter.view;

import com.medicalcenter.management.ManagementException;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.*;
import jakarta.validation.ConstraintViolationException;
import org.springframework.data.domain.Page;

abstract class ManagementPage<T> extends VerticalLayout {
    protected int page; protected static final int SIZE=20;
    protected final Span pageLabel=new Span(); protected final Button previous=new Button("Попередня"), next=new Button("Наступна");
    protected ManagementPage(String title) {setWidthFull();addClassName("mc-page");var h=Ui.heading(title);add(h);}
    protected HorizontalLayout paging() {
        previous.addClickListener(e->{if(page>0){page--;refresh();}}); next.addClickListener(e->{page++;refresh();});
        var bar=Ui.pagination(previous,pageLabel,next);bar.setAlignItems(Alignment.CENTER);return bar;
    }
    protected void pageState(Page<?> result) { pageLabel.setText("Сторінка "+(page+1)+" з "+Math.max(1,result.getTotalPages()));previous.setEnabled(page>0);next.setEnabled(result.hasNext()); }
    protected void fail(Runnable action) { try{action.run();}catch(ManagementException|ConstraintViolationException|IllegalArgumentException ex){Notification.show(ex instanceof ManagementException?ex.getMessage():"Перевірте введені дані");} }
    protected void confirm(String message,Runnable action) {
        var d=new ConfirmDialog();d.setHeader("Підтвердження");d.setText(message);d.setCancelable(true);d.setCancelText("Скасувати");d.setConfirmText("Підтвердити");d.addConfirmListener(e->fail(action));d.open();
    }
    protected void updated(String message) {Notification.show(message);refresh();}
    protected abstract void refresh();
}

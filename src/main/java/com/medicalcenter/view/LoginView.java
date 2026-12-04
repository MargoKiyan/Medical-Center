package com.medicalcenter.view;

import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.login.LoginForm;
import com.vaadin.flow.component.login.LoginI18n;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.*;
import com.vaadin.flow.server.auth.AnonymousAllowed;

@Route("login")
@AnonymousAllowed
@PageTitle("Вхід | Medical Center")
public class LoginView extends VerticalLayout implements BeforeEnterObserver {
    private final LoginForm login = new LoginForm();
    public LoginView() {
        setSizeFull(); setPadding(false); setJustifyContentMode(JustifyContentMode.CENTER);
        addClassName("mc-login");
        var brand = new H1("MEDICAL CENTER");
        brand.addClassName("mc-login-brand");
        var i18n = LoginI18n.createDefault();
        i18n.getForm().setTitle("Вхід до системи"); i18n.getForm().setUsername("Логін");
        i18n.getForm().setPassword("Пароль"); i18n.getForm().setSubmit("Увійти");
        i18n.getErrorMessage().setTitle("Не вдалося увійти");
        i18n.getErrorMessage().setMessage("Перевірте логін і пароль та спробуйте ще раз.");
        login.setI18n(i18n); login.setAction("login"); login.setForgotPasswordButtonVisible(false);
        var card = new Div(brand, login);
        card.addClassName("mc-login-card");
        add(card);
    }
    @Override public void beforeEnter(BeforeEnterEvent event) {
        login.setError(event.getLocation().getQueryParameters().getParameters().containsKey("error"));
    }
}

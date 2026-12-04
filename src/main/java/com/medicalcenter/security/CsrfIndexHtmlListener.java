package com.medicalcenter.security;

import com.vaadin.flow.server.VaadinServiceInitListener;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Component;

@Component
public class CsrfIndexHtmlListener implements VaadinServiceInitListener {
    @Override
    public void serviceInit(com.vaadin.flow.server.ServiceInitEvent event) {
        event.addIndexHtmlRequestListener(response -> {
            var request = response.getVaadinRequest();
            var token = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
            if (token != null) {
                response.getDocument().head().appendElement("meta")
                        .attr("name", "_csrf_parameter").attr("content", token.getParameterName());
                response.getDocument().head().appendElement("meta")
                        .attr("name", "_csrf").attr("content", token.getToken());
            }
        });
    }
}

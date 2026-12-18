package org.springframework.samples.petclinic.ui.views;

import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.ErrorParameter;
import com.vaadin.flow.router.HasErrorParameter;
import com.vaadin.flow.router.ParentLayout;

import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.samples.petclinic.ui.Labels;
import org.springframework.samples.petclinic.ui.MainLayout;

/**
 * Shown when entering a view fails, with the error's message.
 */
@ParentLayout(MainLayout.class)
public class ErrorView extends AbstractPetClinicView implements HasErrorParameter<Exception> {

    private static final Logger LOG = LoggerFactory.getLogger(ErrorView.class);

    private final Span message = Labels.label("", "pc-error-message");

    public ErrorView() {
        message.setId("error-message");
        Image image = new Image("img/pets.svg", "");
        image.setWidth("240px");
        image.addClassName("pc-error-image");
        add(title("Something happened..."), message, image);
        setHorizontalComponentAlignment(Alignment.CENTER, image);
    }

    @Override
    public int setErrorParameter(BeforeEnterEvent event, ErrorParameter<Exception> parameter) {
        LOG.error("Error while showing {}", event.getLocation().getPath(), parameter.getCaughtException());
        Throwable error = relevant(parameter.getCaughtException());
        message.setText(error == null || error.getMessage() == null
                ? "An unexpected error occurred." : error.getMessage());
        return HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
    }

    /** The exception the application threw, not a wrapper around it. */
    private static Throwable relevant(Throwable error) {
        Throwable current = error;
        while (current != null && current.getCause() != null && current.getCause() != current
                && (current.getMessage() == null || current.getClass().getName().startsWith("com.vaadin."))) {
            current = current.getCause();
        }
        return current;
    }
}

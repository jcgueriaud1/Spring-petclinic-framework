package org.springframework.samples.petclinic.ui.views;

import com.vaadin.server.ThemeResource;
import com.vaadin.ui.Alignment;
import com.vaadin.ui.Image;
import com.vaadin.ui.Label;

/**
 * Shown by the UI error handler when something goes wrong. Not a Spring view: it is created with the error.
 */
public class ErrorView extends AbstractPetClinicView {

    public ErrorView(Throwable error) {
        Label message = new Label(error == null || error.getMessage() == null
                ? "An unexpected error occurred." : error.getMessage());
        message.setId("error-message");
        message.addStyleName("pc-error-message");
        Image image = new Image(null, new ThemeResource("img/pets.svg"));
        image.setWidth("240px");
        image.addStyleName("pc-error-image");
        addComponents(title("Something happened..."), message, image);
        setComponentAlignment(image, Alignment.MIDDLE_CENTER);
    }
}

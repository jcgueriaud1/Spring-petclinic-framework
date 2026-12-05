package org.springframework.samples.petclinic.ui.views;

import com.vaadin.navigator.ViewChangeListener.ViewChangeEvent;
import com.vaadin.ui.Button;
import com.vaadin.ui.Label;
import com.vaadin.ui.themes.ValoTheme;

import org.springframework.samples.petclinic.ui.Navigation;

/**
 * Navigator error view, shown for unknown URLs.
 */
public class NotFoundView extends AbstractPetClinicView {

    private final Label message = new Label();

    public NotFoundView() {
        Button home = new Button("Find owners", e -> Navigation.findOwners());
        home.addStyleName(ValoTheme.BUTTON_LINK);
        addComponents(title("Page not found"), message, home);
    }

    @Override
    public void enter(ViewChangeEvent event) {
        message.setValue("There is no page called \"" + event.getViewName() + "\".");
    }
}

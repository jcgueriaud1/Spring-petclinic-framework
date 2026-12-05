package org.springframework.samples.petclinic.ui.views;

import com.vaadin.navigator.View;
import com.vaadin.ui.Label;
import com.vaadin.ui.VerticalLayout;
import com.vaadin.ui.themes.ValoTheme;

/**
 * Base class for PetClinic views: a centered, max-width column with a page title.
 */
public abstract class AbstractPetClinicView extends VerticalLayout implements View {

    protected AbstractPetClinicView() {
        setWidth("100%");
        setMargin(true);
        setSpacing(true);
        addStyleName("pc-view");
    }

    protected Label title(String text) {
        Label title = new Label(text);
        title.addStyleNames(ValoTheme.LABEL_H2, "pc-title");
        return title;
    }

    protected Label subtitle(String text) {
        Label title = new Label(text);
        title.addStyleNames(ValoTheme.LABEL_H3, "pc-subtitle");
        return title;
    }
}

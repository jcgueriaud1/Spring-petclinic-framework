package org.springframework.samples.petclinic.ui.views;

import com.vaadin.navigator.ViewChangeListener.ViewChangeEvent;
import com.vaadin.server.ThemeResource;
import com.vaadin.spring.annotation.SpringView;
import com.vaadin.ui.Alignment;
import com.vaadin.ui.Image;
import com.vaadin.ui.Label;

/**
 * Landing page.
 */
@SpringView(name = WelcomeView.VIEW_NAME)
public class WelcomeView extends AbstractPetClinicView {

    public static final String VIEW_NAME = "";

    @Override
    public void enter(ViewChangeEvent event) {
        removeAllComponents();
        Label title = title("Welcome");
        Image pets = new Image(null, new ThemeResource("img/pets.svg"));
        pets.setWidth("420px");
        pets.addStyleName("pc-welcome-image");
        Label intro = new Label("A Spring Boot + Vaadin 8 take on the classic PetClinic sample.");
        intro.addStyleName("pc-muted");
        addComponents(title, intro, pets);
        setComponentAlignment(pets, Alignment.MIDDLE_CENTER);
    }
}

package org.springframework.samples.petclinic.ui.views;

import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.router.Route;

import org.springframework.samples.petclinic.ui.Labels;
import org.springframework.samples.petclinic.ui.MainLayout;

/**
 * Landing page.
 */
@Route(value = WelcomeView.VIEW_NAME, layout = MainLayout.class)
public class WelcomeView extends AbstractPetClinicView {

    public static final String VIEW_NAME = "";

    public WelcomeView() {
        Image pets = new Image("img/pets.svg", "");
        pets.setWidth("420px");
        pets.addClassName("pc-welcome-image");
        add(title("Welcome"),
                Labels.label("A Spring Boot + Vaadin 8 take on the classic PetClinic sample.", "pc-muted"),
                pets);
        setHorizontalComponentAlignment(Alignment.CENTER, pets);
    }
}

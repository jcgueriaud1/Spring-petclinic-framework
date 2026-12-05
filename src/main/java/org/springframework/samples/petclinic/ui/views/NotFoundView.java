package org.springframework.samples.petclinic.ui.views;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.ErrorParameter;
import com.vaadin.flow.router.HasErrorParameter;
import com.vaadin.flow.router.NotFoundException;
import com.vaadin.flow.router.ParentLayout;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.samples.petclinic.ui.Labels;
import org.springframework.samples.petclinic.ui.MainLayout;
import org.springframework.samples.petclinic.ui.Navigation;

/**
 * Shown for unknown paths.
 */
@ParentLayout(MainLayout.class)
public class NotFoundView extends AbstractPetClinicView implements HasErrorParameter<NotFoundException> {

    private final Span message = Labels.label("");

    public NotFoundView() {
        Button home = new Button("Find owners", e -> Navigation.findOwners());
        home.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
        home.addClassName("pc-link");
        add(title("Page not found"), message, home);
    }

    @Override
    public int setErrorParameter(BeforeEnterEvent event, ErrorParameter<NotFoundException> parameter) {
        message.setText("There is no page called \"" + event.getLocation().getPath() + "\".");
        return HttpServletResponse.SC_NOT_FOUND;
    }
}

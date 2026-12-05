package org.springframework.samples.petclinic.ui.views;

import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.HasDynamicTitle;

import org.springframework.samples.petclinic.ui.Labels;

/**
 * Base class for PetClinic views: a column with a page title. Every view has the application's title.
 */
public abstract class AbstractPetClinicView extends VerticalLayout implements HasDynamicTitle {

    public static final String PAGE_TITLE = "PetClinic :: a Spring Framework demonstration";

    protected AbstractPetClinicView() {
        setWidthFull();
        setPadding(true);
        setSpacing(true);
        addClassName("pc-view");
    }

    @Override
    public String getPageTitle() {
        return PAGE_TITLE;
    }

    protected Span title(String text) {
        return Labels.label(text, "pc-title");
    }

    protected Span subtitle(String text) {
        return Labels.label(text, "pc-subtitle");
    }

    /** The path after the view's own path, as the Vaadin 8 view parameters: {@code "6/8"} for {@code pet-edit/6/8}. */
    protected static String parameters(BeforeEnterEvent event) {
        return event.getRouteParameters().get("params").orElse("");
    }
}

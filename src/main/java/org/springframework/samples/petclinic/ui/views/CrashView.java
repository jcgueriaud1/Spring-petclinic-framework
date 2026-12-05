package org.springframework.samples.petclinic.ui.views;

import com.vaadin.navigator.ViewChangeListener.ViewChangeEvent;
import com.vaadin.spring.annotation.SpringView;

/**
 * Showcases what happens when an exception is thrown while entering a view.
 */
@SpringView(name = CrashView.VIEW_NAME)
public class CrashView extends AbstractPetClinicView {

    public static final String VIEW_NAME = "oups";

    @Override
    public void enter(ViewChangeEvent event) {
        throw new IllegalStateException(
                "Expected: view used to showcase what happens when an exception is thrown");
    }
}

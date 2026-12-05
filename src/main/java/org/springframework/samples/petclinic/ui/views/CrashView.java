package org.springframework.samples.petclinic.ui.views;

import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;

import org.springframework.samples.petclinic.ui.MainLayout;

/**
 * Showcases what happens when an exception is thrown while entering a view.
 */
@Route(value = CrashView.VIEW_NAME, layout = MainLayout.class)
public class CrashView extends AbstractPetClinicView implements BeforeEnterObserver {

    public static final String VIEW_NAME = "oups";

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        throw new IllegalStateException(
                "Expected: view used to showcase what happens when an exception is thrown");
    }
}

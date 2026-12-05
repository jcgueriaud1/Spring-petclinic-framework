package org.springframework.samples.petclinic.ui;

import com.vaadin.server.Resource;
import com.vaadin.ui.Button;

/**
 * Small factory for buttons with caption, icon and click listener.
 */
public final class Buttons {

    private Buttons() {
    }

    public static Button create(String caption, Resource icon, Button.ClickListener listener) {
        Button button = new Button(caption, icon);
        button.addClickListener(listener);
        return button;
    }
}

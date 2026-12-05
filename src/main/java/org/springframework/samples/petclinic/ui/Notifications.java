package org.springframework.samples.petclinic.ui;

import com.vaadin.flow.component.notification.Notification;

/**
 * Vaadin 8's tray notification: bottom right, closes by itself after three seconds.
 */
public final class Notifications {

    private Notifications() {
    }

    public static Notification tray(String text) {
        return Notification.show(text, 3000, Notification.Position.BOTTOM_END);
    }
}

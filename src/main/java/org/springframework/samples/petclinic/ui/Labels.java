package org.springframework.samples.petclinic.ui;

import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.dom.Element;

/**
 * A Vaadin 8 {@code Label} migrated for the Parity Migration: a {@link Span} that keeps the class {@code v-label}.
 */
public final class Labels {

    private Labels() {
    }

    public static Span label(String text, String... classNames) {
        Span label = new Span(text == null ? "" : text);
        label.addClassName("v-label");
        label.addClassNames(classNames);
        return label;
    }

    /** A label whose text is bold, as the Vaadin 8 labels that wrapped their text in {@code <b>}. */
    public static Span bold(String text, String... classNames) {
        Span label = label("", classNames);
        label.getElement().appendChild(new Element("b").setText(text == null ? "" : text));
        return label;
    }
}

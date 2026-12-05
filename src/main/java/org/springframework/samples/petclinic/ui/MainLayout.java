package org.springframework.samples.petclinic.ui;

import java.util.LinkedHashMap;
import java.util.Map;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasElement;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.dom.Element;
import com.vaadin.flow.router.AfterNavigationEvent;
import com.vaadin.flow.router.AfterNavigationObserver;
import com.vaadin.flow.router.RouterLayout;

import org.springframework.samples.petclinic.ui.views.CrashView;
import org.springframework.samples.petclinic.ui.views.FindOwnersView;
import org.springframework.samples.petclinic.ui.views.VetsView;
import org.springframework.samples.petclinic.ui.views.WelcomeView;

/**
 * The layout of every view: a top navigation bar and the view area, a centered column.
 */
public class MainLayout extends Div implements RouterLayout, AfterNavigationObserver {

    private final Div page = new Div();
    private final Map<String, Button> navButtons = new LinkedHashMap<>();

    public MainLayout() {
        addClassName("pc-root");
        setSizeFull();
        page.addClassName("pc-page");
        Div viewContainer = new Div(page);
        viewContainer.addClassName("pc-view-container");
        add(buildNavbar(), viewContainer);
    }

    private Component buildNavbar() {
        Span brand = Labels.label("", "pc-brand");
        brand.add(VaadinIcon.HEART.create());
        brand.getElement().appendChild(new Element("span").setText(" Pet"), new Element("b").setText("Clinic"));

        Div items = new Div(
                navButton("Home", VaadinIcon.HOME, WelcomeView.VIEW_NAME),
                navButton("Find owners", VaadinIcon.SEARCH, FindOwnersView.VIEW_NAME),
                navButton("Veterinarians", VaadinIcon.LIST, VetsView.VIEW_NAME),
                navButton("Error", VaadinIcon.WARNING, CrashView.VIEW_NAME));
        items.addClassName("pc-nav-items");

        Div navbar = new Div(brand, items);
        navbar.addClassName("pc-navbar");
        return navbar;
    }

    private Button navButton(String caption, VaadinIcon icon, String viewName) {
        Button button = new Button(caption, icon.create(), e -> Navigation.go(viewName));
        button.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        button.addClassName("pc-nav-item");
        button.setId("nav-" + (viewName.isEmpty() ? "home" : viewName));
        navButtons.put(viewName, button);
        return button;
    }

    @Override
    public void showRouterLayoutContent(HasElement content) {
        page.removeAll();
        if (content != null) {
            page.getElement().appendChild(content.getElement());
        }
    }

    @Override
    public void afterNavigation(AfterNavigationEvent event) {
        String path = event.getLocation().getPath();
        String first = path.isEmpty() ? "" : path.split("/")[0];
        String section = Sections.of(first);
        navButtons.forEach((name, button) -> button.setClassName("active", name.equals(section)));
    }

    /**
     * Maps every view to the navbar section it belongs to.
     */
    static final class Sections {
        private Sections() {
        }

        static String of(String viewName) {
            if (viewName == null) {
                return "";
            }
            switch (viewName) {
            case VetsView.VIEW_NAME:
                return VetsView.VIEW_NAME;
            case CrashView.VIEW_NAME:
                return CrashView.VIEW_NAME;
            case WelcomeView.VIEW_NAME:
                return WelcomeView.VIEW_NAME;
            default:
                // owners, owner details, owner/pet/visit editors
                return FindOwnersView.VIEW_NAME;
            }
        }
    }
}

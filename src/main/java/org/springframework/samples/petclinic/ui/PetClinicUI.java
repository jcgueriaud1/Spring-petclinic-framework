package org.springframework.samples.petclinic.ui;

import com.vaadin.annotations.Theme;
import com.vaadin.annotations.Title;
import com.vaadin.annotations.Viewport;
import com.vaadin.icons.VaadinIcons;
import com.vaadin.navigator.View;
import com.vaadin.navigator.ViewDisplay;
import com.vaadin.server.DefaultErrorHandler;
import com.vaadin.server.Resource;
import com.vaadin.server.VaadinRequest;
import com.vaadin.spring.annotation.SpringUI;
import com.vaadin.spring.annotation.SpringViewDisplay;
import com.vaadin.ui.Button;
import com.vaadin.ui.Component;
import com.vaadin.ui.CssLayout;
import com.vaadin.ui.Label;
import com.vaadin.ui.Panel;
import com.vaadin.ui.UI;
import com.vaadin.ui.VerticalLayout;
import com.vaadin.ui.themes.ValoTheme;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.samples.petclinic.ui.views.CrashView;
import org.springframework.samples.petclinic.ui.views.ErrorView;
import org.springframework.samples.petclinic.ui.views.NotFoundView;
import org.springframework.samples.petclinic.ui.views.FindOwnersView;
import org.springframework.samples.petclinic.ui.views.VetsView;
import org.springframework.samples.petclinic.ui.views.WelcomeView;

/**
 * Main Vaadin UI: a top navigation bar, the view area driven by the Spring navigator, and a footer.
 */
@SpringUI
@SpringViewDisplay
@Theme("petclinic")
@Title("PetClinic :: a Spring Framework demonstration")
@Viewport("width=device-width, initial-scale=1")
public class PetClinicUI extends UI implements ViewDisplay {

    private final Panel viewContainer = new Panel();
    private final Map<String, Button> navButtons = new LinkedHashMap<>();

    @Override
    protected void init(VaadinRequest request) {
        VerticalLayout root = new VerticalLayout();
        root.setSizeFull();
        root.setMargin(false);
        root.setSpacing(false);
        root.addStyleName("pc-root");

        viewContainer.setSizeFull();
        viewContainer.addStyleNames(ValoTheme.PANEL_BORDERLESS, "pc-view-container");

        root.addComponents(buildNavbar(), viewContainer);
        root.setExpandRatio(viewContainer, 1);
        setContent(root);

        getNavigator().setErrorView(new NotFoundView());
        getNavigator().addViewChangeListener(event -> {
            highlight(event.getViewName());
            return true;
        });

        setErrorHandler(event -> {
            Throwable cause = DefaultErrorHandler.findRelevantThrowable(event.getThrowable());
            showView(new ErrorView(cause));
            highlight(CrashView.VIEW_NAME);
        });
    }

    private Component buildNavbar() {
        CssLayout navbar = new CssLayout();
        navbar.addStyleName("pc-navbar");
        navbar.setWidth("100%");

        Label brand = new Label(VaadinIcons.HEART.getHtml() + " Pet<b>Clinic</b>",
                com.vaadin.shared.ui.ContentMode.HTML);
        brand.addStyleName("pc-brand");
        navbar.addComponent(brand);

        CssLayout items = new CssLayout();
        items.addStyleName("pc-nav-items");
        items.addComponents(
                navButton("Home", VaadinIcons.HOME, WelcomeView.VIEW_NAME),
                navButton("Find owners", VaadinIcons.SEARCH, FindOwnersView.VIEW_NAME),
                navButton("Veterinarians", VaadinIcons.LIST, VetsView.VIEW_NAME),
                navButton("Error", VaadinIcons.WARNING, CrashView.VIEW_NAME));
        navbar.addComponent(items);
        return navbar;
    }

    private Button navButton(String caption, Resource icon, String viewName) {
        Button button = Buttons.create(caption, icon, e -> getNavigator().navigateTo(viewName));
        button.addStyleNames(ValoTheme.BUTTON_BORDERLESS, "pc-nav-item");
        button.setId("nav-" + (viewName.isEmpty() ? "home" : viewName));
        navButtons.put(viewName, button);
        return button;
    }

    private void highlight(String viewName) {
        String section = Sections.of(viewName);
        navButtons.forEach((name, button) -> {
            if (name.equals(section)) {
                button.addStyleName("active");
            } else {
                button.removeStyleName("active");
            }
        });
    }

    @Override
    public void showView(View view) {
        Component content = view.getViewComponent();
        // Center the view in a max-width column
        CssLayout page = new CssLayout(content);
        page.setWidth("100%");
        page.addStyleName("pc-page");
        viewContainer.setContent(page);
        viewContainer.setScrollTop(0);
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

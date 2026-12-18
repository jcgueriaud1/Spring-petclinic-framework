package org.springframework.samples.petclinic.ui.views;

import java.util.List;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;

import org.springframework.samples.petclinic.owner.Owner;
import org.springframework.samples.petclinic.owner.OwnerRepository;
import org.springframework.samples.petclinic.owner.Pet;
import org.springframework.samples.petclinic.ui.MainLayout;
import org.springframework.samples.petclinic.ui.Navigation;
import org.springframework.samples.petclinic.system.Services;

/**
 * Search owners by last name and list the results. Parameters: an optional last name.
 */
@Route(value = FindOwnersView.VIEW_NAME + "/:params*", layout = MainLayout.class)
public class FindOwnersView extends AbstractPetClinicView implements BeforeEnterObserver {

    public static final String VIEW_NAME = "owners";

    /** Rows the grid shows before it scrolls, as on Vaadin 8. */
    private static final int VISIBLE_ROWS = 10;

    private final OwnerRepository owners;

    private final TextField lastName = new TextField("Last name");
    private final Grid<Owner> grid = new Grid<>();

    /** The constructor Vaadin calls. */
    public FindOwnersView() {
        this(Services.owners());
    }

    public FindOwnersView(OwnerRepository owners) {
        this.owners = owners;

        lastName.setId("lastName");
        lastName.setPlaceholder("e.g. Davis");
        lastName.setWidth("280px");
        // the search sets the error itself, as setComponentError did on Vaadin 8
        lastName.setManualValidation(true);

        Button find = new Button("Find Owner", VaadinIcon.SEARCH.create(), e -> find(true));
        find.setId("find-owner");
        find.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        find.addClickShortcut(Key.ENTER);

        Button add = new Button("Add Owner", VaadinIcon.PLUS.create(), e -> Navigation.newOwner());
        add.setId("add-owner");

        HorizontalLayout search = new HorizontalLayout(lastName, find, add);
        search.setDefaultVerticalComponentAlignment(Alignment.BASELINE);

        grid.setId("owners-grid");
        grid.addComponentColumn(owner -> {
            Button link = new Button(owner.getFullName(), e -> Navigation.ownerDetails(owner.getId()));
            link.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
            link.addClassName("pc-link");
            return link;
        }).setHeader("Name").setComparator((a, b) -> a.getFullName().compareToIgnoreCase(b.getFullName()))
                .setSortable(true);
        grid.addColumn(Owner::getAddress).setHeader("Address");
        grid.addColumn(Owner::getCity).setHeader("City");
        grid.addColumn(Owner::getTelephone).setHeader("Telephone");
        grid.addColumn(owner -> String.join(", ",
                owner.getPetsSorted().stream().map(Pet::getName).toArray(String[]::new))).setHeader("Pets");
        grid.setWidthFull();
        grid.addItemDoubleClickListener(e -> Navigation.ownerDetails(e.getItem().getId()));

        add(title("Find Owners"), search, grid);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        String parameters = parameters(event);
        if (!parameters.isEmpty()) {
            lastName.setValue(parameters);
        }
        find(false);
        lastName.focus();
    }

    /**
     * Mirrors the original PetClinic behaviour: an empty search lists everybody, a unique match goes straight to the
     * owner page, no match shows an error.
     */
    private void find(boolean jumpToSingleResult) {
        lastName.setInvalid(false);
        lastName.setErrorMessage(null);
        List<Owner> results = owners.findByLastName(lastName.getValue().trim());
        if (results.isEmpty()) {
            lastName.setErrorMessage("has not been found");
            lastName.setInvalid(true);
        } else if (results.size() == 1 && jumpToSingleResult) {
            Navigation.ownerDetails(results.get(0).getId());
            return;
        }
        grid.setItems(results);
        if (results.size() <= VISIBLE_ROWS) {
            grid.setAllRowsVisible(true);
        } else {
            grid.setAllRowsVisible(false);
            grid.setHeight("calc(var(--lumo-size-xl) * " + (VISIBLE_ROWS + 1) + ")");
        }
    }
}

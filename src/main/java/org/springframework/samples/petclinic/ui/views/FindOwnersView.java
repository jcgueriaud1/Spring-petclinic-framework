package org.springframework.samples.petclinic.ui.views;

import java.util.List;

import com.vaadin.event.ShortcutAction.KeyCode;
import com.vaadin.icons.VaadinIcons;
import com.vaadin.navigator.ViewChangeListener.ViewChangeEvent;
import com.vaadin.server.UserError;
import com.vaadin.spring.annotation.SpringView;
import com.vaadin.ui.Alignment;
import com.vaadin.ui.Button;
import com.vaadin.ui.Grid;
import com.vaadin.ui.HorizontalLayout;
import com.vaadin.ui.TextField;
import com.vaadin.ui.themes.ValoTheme;

import org.springframework.samples.petclinic.owner.Owner;
import org.springframework.samples.petclinic.owner.OwnerRepository;
import org.springframework.samples.petclinic.owner.Pet;
import org.springframework.samples.petclinic.ui.Buttons;
import org.springframework.samples.petclinic.ui.Navigation;

/**
 * Search owners by last name and list the results.
 */
@SpringView(name = FindOwnersView.VIEW_NAME)
public class FindOwnersView extends AbstractPetClinicView {

    public static final String VIEW_NAME = "owners";

    private final OwnerRepository owners;

    private final TextField lastName = new TextField("Last name");
    private final Grid<Owner> grid = new Grid<>(Owner.class);

    public FindOwnersView(OwnerRepository owners) {
        this.owners = owners;

        lastName.setId("lastName");
        lastName.setPlaceholder("e.g. Davis");
        lastName.setWidth("280px");

        Button find = Buttons.create("Find Owner", VaadinIcons.SEARCH, e -> find(true));
        find.setId("find-owner");
        find.addStyleName(ValoTheme.BUTTON_PRIMARY);
        find.setClickShortcut(KeyCode.ENTER);

        Button add = Buttons.create("Add Owner", VaadinIcons.PLUS, e -> Navigation.newOwner());
        add.setId("add-owner");

        HorizontalLayout search = new HorizontalLayout(lastName, find, add);
        search.setDefaultComponentAlignment(Alignment.BOTTOM_LEFT);

        grid.setId("owners-grid");
        grid.setColumns();
        grid.addComponentColumn(owner -> {
            Button link = new Button(owner.getFullName(), e -> Navigation.ownerDetails(owner.getId()));
            link.addStyleNames(ValoTheme.BUTTON_LINK, "pc-link");
            return link;
        }).setCaption("Name").setComparator((a, b) -> a.getFullName().compareToIgnoreCase(b.getFullName()))
                .setSortable(true);
        grid.addColumn(Owner::getAddress).setCaption("Address");
        grid.addColumn(Owner::getCity).setCaption("City");
        grid.addColumn(Owner::getTelephone).setCaption("Telephone");
        grid.addColumn(owner -> String.join(", ",
                owner.getPetsSorted().stream().map(Pet::getName).toArray(String[]::new))).setCaption("Pets");
        grid.setWidth("100%");
        grid.setHeightByRows(10);
        grid.addItemClickListener(e -> {
            if (e.getMouseEventDetails().isDoubleClick()) {
                Navigation.ownerDetails(e.getItem().getId());
            }
        });

        addComponents(title("Find Owners"), search, grid);
    }

    @Override
    public void enter(ViewChangeEvent event) {
        if (!event.getParameters().isEmpty()) {
            lastName.setValue(event.getParameters());
        }
        find(false);
        lastName.focus();
    }

    /**
     * Mirrors the original PetClinic behaviour: an empty search lists everybody, a unique match goes straight to the
     * owner page, no match shows an error.
     */
    private void find(boolean jumpToSingleResult) {
        lastName.setComponentError(null);
        List<Owner> results = owners.findByLastName(lastName.getValue().trim());
        if (results.isEmpty()) {
            lastName.setComponentError(new UserError("has not been found"));
        } else if (results.size() == 1 && jumpToSingleResult) {
            Navigation.ownerDetails(results.get(0).getId());
            return;
        }
        grid.setItems(results);
        grid.setHeightByRows(Math.max(1, Math.min(results.size(), 10)));
    }
}

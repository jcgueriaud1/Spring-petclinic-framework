package org.springframework.samples.petclinic.ui.views;

import java.time.format.DateTimeFormatter;

import com.vaadin.icons.VaadinIcons;
import com.vaadin.navigator.ViewChangeListener.ViewChangeEvent;
import com.vaadin.spring.annotation.SpringView;
import com.vaadin.ui.Button;
import com.vaadin.ui.Component;
import com.vaadin.ui.CssLayout;
import com.vaadin.ui.FormLayout;
import com.vaadin.ui.Grid;
import com.vaadin.ui.HorizontalLayout;
import com.vaadin.ui.Label;
import com.vaadin.ui.VerticalLayout;
import com.vaadin.ui.themes.ValoTheme;

import org.springframework.samples.petclinic.owner.Owner;
import org.springframework.samples.petclinic.owner.OwnerRepository;
import org.springframework.samples.petclinic.owner.Pet;
import org.springframework.samples.petclinic.owner.Visit;
import org.springframework.samples.petclinic.ui.Buttons;
import org.springframework.samples.petclinic.ui.Navigation;
import org.springframework.samples.petclinic.ui.ViewParams;

/**
 * Owner information with the owner's pets and their visits. Parameters: {@code ownerId}.
 */
@SpringView(name = OwnerDetailsView.VIEW_NAME)
public class OwnerDetailsView extends AbstractPetClinicView {

    public static final String VIEW_NAME = "owner";

    static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

    private final OwnerRepository owners;

    public OwnerDetailsView(OwnerRepository owners) {
        this.owners = owners;
    }

    @Override
    public void enter(ViewChangeEvent event) {
        Owner owner = ViewParams.intAt(event.getParameters(), 0)
                .flatMap(owners::findById)
                .orElseThrow(() -> new IllegalArgumentException("Owner not found: " + event.getParameters()));

        removeAllComponents();
        addComponent(title("Owner Information"));
        addComponent(ownerInfo(owner));

        Button edit = Buttons.create("Edit Owner", VaadinIcons.EDIT, e -> Navigation.editOwner(owner.getId()));
        edit.setId("edit-owner");
        Button addPet = Buttons.create("Add New Pet", VaadinIcons.PLUS, e -> Navigation.newPet(owner.getId()));
        addPet.setId("add-pet");
        addPet.addStyleName(ValoTheme.BUTTON_PRIMARY);
        addComponent(new HorizontalLayout(edit, addPet));

        addComponent(subtitle("Pets and Visits"));
        if (owner.getPets().isEmpty()) {
            Label none = new Label("This owner has no pets yet.");
            none.addStyleName("pc-muted");
            addComponent(none);
        }
        for (Pet pet : owner.getPetsSorted()) {
            addComponent(petCard(owner, pet));
        }
    }

    private Component ownerInfo(Owner owner) {
        FormLayout info = new FormLayout();
        info.addStyleName("pc-info");
        info.setMargin(false);
        info.addComponents(
                value("Name", "<b>" + escape(owner.getFullName()) + "</b>", "owner-name"),
                value("Address", escape(owner.getAddress()), "owner-address"),
                value("City", escape(owner.getCity()), "owner-city"),
                value("Telephone", escape(owner.getTelephone()), "owner-telephone"));
        return info;
    }

    private Component petCard(Owner owner, Pet pet) {
        FormLayout petInfo = new FormLayout(
                value("Name", "<b>" + escape(pet.getName()) + "</b>", null),
                value("Birth Date", pet.getBirthDate() == null ? "" : DATE_FORMAT.format(pet.getBirthDate()), null),
                value("Type", escape(String.valueOf(pet.getType())), null));
        petInfo.setMargin(false);
        petInfo.setWidth("280px");

        Grid<Visit> visits = new Grid<>();
        visits.addColumn(v -> v.getDate() == null ? "" : DATE_FORMAT.format(v.getDate()))
                .setCaption("Visit Date").setWidth(140);
        visits.addColumn(Visit::getDescription).setCaption("Description");
        visits.setItems(pet.getVisits());
        visits.setWidth("100%");
        visits.setHeightByRows(Math.max(1, pet.getVisits().size()));
        visits.setSelectionMode(Grid.SelectionMode.NONE);

        Button editPet = new Button("Edit Pet", e -> Navigation.editPet(owner.getId(), pet.getId()));
        editPet.addStyleNames(ValoTheme.BUTTON_LINK, ValoTheme.BUTTON_SMALL);
        Button addVisit = new Button("Add Visit", e -> Navigation.newVisit(owner.getId(), pet.getId()));
        addVisit.addStyleNames(ValoTheme.BUTTON_LINK, ValoTheme.BUTTON_SMALL);

        Component visitArea;
        if (pet.getVisits().isEmpty()) {
            Label none = new Label("No visits yet.");
            none.addStyleName("pc-muted");
            visitArea = none;
        } else {
            visitArea = visits;
        }
        VerticalLayout right = new VerticalLayout(visitArea, new HorizontalLayout(editPet, addVisit));
        right.setMargin(false);
        right.setWidth("100%");

        HorizontalLayout card = new HorizontalLayout(petInfo, right);
        card.setWidth("100%");
        card.setExpandRatio(right, 1);

        CssLayout wrapper = new CssLayout(card);
        wrapper.addStyleName("pc-card");
        wrapper.setWidth("100%");
        wrapper.setId("pet-" + pet.getId());
        return wrapper;
    }

    static Label value(String caption, String html, String id) {
        Label label = new Label(html, com.vaadin.shared.ui.ContentMode.HTML);
        label.setCaption(caption);
        if (id != null) {
            label.setId(id);
        }
        return label;
    }

    static String escape(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}

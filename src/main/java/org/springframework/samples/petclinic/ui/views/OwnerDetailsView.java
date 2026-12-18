package org.springframework.samples.petclinic.ui.views;

import java.time.format.DateTimeFormatter;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;

import org.springframework.samples.petclinic.owner.Owner;
import org.springframework.samples.petclinic.owner.OwnerRepository;
import org.springframework.samples.petclinic.owner.Pet;
import org.springframework.samples.petclinic.owner.Visit;
import org.springframework.samples.petclinic.ui.Labels;
import org.springframework.samples.petclinic.ui.MainLayout;
import org.springframework.samples.petclinic.ui.Navigation;
import org.springframework.samples.petclinic.ui.ViewParams;
import org.springframework.samples.petclinic.system.Services;

/**
 * Owner information with the owner's pets and their visits. Parameters: {@code ownerId}.
 */
@Route(value = OwnerDetailsView.VIEW_NAME + "/:params*", layout = MainLayout.class)
public class OwnerDetailsView extends AbstractPetClinicView implements BeforeEnterObserver {

    public static final String VIEW_NAME = "owner";

    static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

    private final OwnerRepository owners;

    /** The constructor Vaadin calls. */
    public OwnerDetailsView() {
        this(Services.owners());
    }

    public OwnerDetailsView(OwnerRepository owners) {
        this.owners = owners;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        String parameters = parameters(event);
        Owner owner = ViewParams.intAt(parameters, 0)
                .flatMap(owners::findById)
                .orElseThrow(() -> new IllegalArgumentException("Owner not found: " + parameters));

        removeAll();
        add(title("Owner Information"));
        add(ownerInfo(owner));

        Button edit = new Button("Edit Owner", VaadinIcon.EDIT.create(), e -> Navigation.editOwner(owner.getId()));
        edit.setId("edit-owner");
        Button addPet = new Button("Add New Pet", VaadinIcon.PLUS.create(), e -> Navigation.newPet(owner.getId()));
        addPet.setId("add-pet");
        addPet.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        add(new HorizontalLayout(edit, addPet));

        add(subtitle("Pets and Visits"));
        if (owner.getPets().isEmpty()) {
            add(Labels.label("This owner has no pets yet.", "pc-muted"));
        }
        for (Pet pet : owner.getPetsSorted()) {
            add(petCard(owner, pet));
        }
    }

    private Component ownerInfo(Owner owner) {
        FormLayout info = new FormLayout();
        info.addClassName("pc-info");
        info.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1, FormLayout.ResponsiveStep.LabelsPosition.ASIDE));
        info.addFormItem(withId(Labels.bold(owner.getFullName()), "owner-name"), "Name");
        info.addFormItem(withId(Labels.label(owner.getAddress()), "owner-address"), "Address");
        info.addFormItem(withId(Labels.label(owner.getCity()), "owner-city"), "City");
        info.addFormItem(withId(Labels.label(owner.getTelephone()), "owner-telephone"), "Telephone");
        return info;
    }

    private Component petCard(Owner owner, Pet pet) {
        FormLayout petInfo = new FormLayout();
        petInfo.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1, FormLayout.ResponsiveStep.LabelsPosition.ASIDE));
        petInfo.addFormItem(Labels.bold(pet.getName()), "Name");
        petInfo.addFormItem(Labels.label(pet.getBirthDate() == null ? "" : DATE_FORMAT.format(pet.getBirthDate())),
                "Birth Date");
        petInfo.addFormItem(Labels.label(String.valueOf(pet.getType())), "Type");
        petInfo.setWidth("280px");

        Button editPet = new Button("Edit Pet", e -> Navigation.editPet(owner.getId(), pet.getId()));
        editPet.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE, ButtonVariant.LUMO_SMALL);
        Button addVisit = new Button("Add Visit", e -> Navigation.newVisit(owner.getId(), pet.getId()));
        addVisit.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE, ButtonVariant.LUMO_SMALL);

        Component visitArea;
        if (pet.getVisits().isEmpty()) {
            visitArea = Labels.label("No visits yet.", "pc-muted");
        } else {
            Grid<Visit> visits = new Grid<>();
            visits.addColumn(v -> v.getDate() == null ? "" : DATE_FORMAT.format(v.getDate()))
                    .setHeader("Visit Date").setWidth("140px").setFlexGrow(0);
            visits.addColumn(Visit::getDescription).setHeader("Description");
            visits.setItems(pet.getVisits());
            visits.setWidthFull();
            visits.setAllRowsVisible(true);
            visits.setSelectionMode(Grid.SelectionMode.NONE);
            visitArea = visits;
        }
        VerticalLayout right = new VerticalLayout(visitArea, new HorizontalLayout(editPet, addVisit));
        right.setPadding(false);
        right.setWidthFull();

        HorizontalLayout card = new HorizontalLayout(petInfo, right);
        card.setWidthFull();
        card.setFlexGrow(1, right);

        Div wrapper = new Div(card);
        wrapper.addClassName("pc-card");
        wrapper.setWidthFull();
        wrapper.setId("pet-" + pet.getId());
        return wrapper;
    }

    private static Span withId(Span label, String id) {
        label.setId(id);
        return label;
    }
}

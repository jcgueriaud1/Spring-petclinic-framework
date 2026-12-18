package org.springframework.samples.petclinic.ui.views;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.BeanValidationBinder;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;

import org.springframework.samples.petclinic.owner.Owner;
import org.springframework.samples.petclinic.owner.OwnerRepository;
import org.springframework.samples.petclinic.owner.Pet;
import org.springframework.samples.petclinic.owner.Visit;
import org.springframework.samples.petclinic.ui.DateFields;
import org.springframework.samples.petclinic.ui.MainLayout;
import org.springframework.samples.petclinic.ui.Navigation;
import org.springframework.samples.petclinic.ui.Notifications;
import org.springframework.samples.petclinic.ui.ViewParams;
import org.springframework.samples.petclinic.system.Services;

/**
 * Add a visit for a pet. Parameters: {@code ownerId/petId}.
 */
@Route(value = VisitEditorView.VIEW_NAME + "/:params*", layout = MainLayout.class)
public class VisitEditorView extends AbstractPetClinicView implements BeforeEnterObserver {

    public static final String VIEW_NAME = "visit-new";

    private final OwnerRepository owners;

    private final Grid<Pet> petGrid = new Grid<>();
    private final DatePicker date = DateFields.create("Date");
    private final TextField description = new TextField("Description");
    private final Grid<Visit> previous = new Grid<>();

    private final Binder<Visit> binder = new BeanValidationBinder<>(Visit.class);

    private Owner owner;
    private Pet pet;
    private Visit visit;

    /** The constructor Vaadin calls. */
    public VisitEditorView() {
        this(Services.owners());
    }

    public VisitEditorView(OwnerRepository owners) {
        this.owners = owners;

        petGrid.addColumn(Pet::getName).setHeader("Name");
        petGrid.addColumn(p -> p.getBirthDate() == null ? "" : OwnerDetailsView.DATE_FORMAT.format(p.getBirthDate()))
                .setHeader("Birth Date");
        petGrid.addColumn(p -> String.valueOf(p.getType())).setHeader("Type");
        petGrid.addColumn(p -> p.getOwner().getFullName()).setHeader("Owner");
        petGrid.setAllRowsVisible(true);
        petGrid.setWidthFull();
        petGrid.setSelectionMode(Grid.SelectionMode.NONE);

        date.setId("date");
        description.setId("description");
        description.setWidth("420px");
        binder.forField(date).asRequired("is required").bind("date");
        binder.forField(description).asRequired("is required").bind("description");

        Button save = new Button("Add Visit", e -> save());
        save.setId("save-visit");
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button cancel = new Button("Cancel", e -> Navigation.ownerDetails(owner.getId()));

        FormLayout form = new FormLayout(date, description, new HorizontalLayout(save, cancel));
        form.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1));
        form.setMaxWidth("420px");

        previous.addColumn(v -> v.getDate() == null ? "" : OwnerDetailsView.DATE_FORMAT.format(v.getDate()))
                .setHeader("Date").setWidth("140px").setFlexGrow(0);
        previous.addColumn(Visit::getDescription).setHeader("Description");
        previous.setWidthFull();
        previous.setAllRowsVisible(true);
        previous.setSelectionMode(Grid.SelectionMode.NONE);

        add(title("New Visit"), subtitle("Pet"), petGrid, form, subtitle("Previous Visits"), previous);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        String params = parameters(event);
        owner = ViewParams.intAt(params, 0).flatMap(owners::findById)
                .orElseThrow(() -> new IllegalArgumentException("Owner not found: " + params));
        pet = ViewParams.intAt(params, 1).map(owner::getPet)
                .orElseThrow(() -> new IllegalArgumentException("Pet not found: " + params));
        visit = new Visit();

        petGrid.setItems(pet);
        previous.setItems(pet.getVisits());
        binder.readBean(visit);
        description.focus();
    }

    private void save() {
        if (binder.writeBeanIfValid(visit)) {
            pet.addVisit(visit);
            owners.save(owner);
            Notifications.tray("Your visit has been booked");
            Navigation.ownerDetails(owner.getId());
        } else {
            binder.validate();
        }
    }
}

package org.springframework.samples.petclinic.ui.views;

import com.vaadin.data.BeanValidationBinder;
import com.vaadin.data.Binder;
import com.vaadin.navigator.ViewChangeListener.ViewChangeEvent;
import com.vaadin.spring.annotation.SpringView;
import com.vaadin.ui.Button;
import com.vaadin.ui.DateField;
import com.vaadin.ui.FormLayout;
import com.vaadin.ui.Grid;
import com.vaadin.ui.HorizontalLayout;
import com.vaadin.ui.Notification;
import com.vaadin.ui.TextField;
import com.vaadin.ui.themes.ValoTheme;

import org.springframework.samples.petclinic.owner.Owner;
import org.springframework.samples.petclinic.owner.OwnerRepository;
import org.springframework.samples.petclinic.owner.Pet;
import org.springframework.samples.petclinic.owner.Visit;
import org.springframework.samples.petclinic.ui.Navigation;
import org.springframework.samples.petclinic.ui.ViewParams;

/**
 * Add a visit for a pet. Parameters: {@code ownerId/petId}.
 */
@SpringView(name = VisitEditorView.VIEW_NAME)
public class VisitEditorView extends AbstractPetClinicView {

    public static final String VIEW_NAME = "visit-new";

    private final OwnerRepository owners;

    private final Grid<Pet> petGrid = new Grid<>();
    private final DateField date = new DateField("Date");
    private final TextField description = new TextField("Description");
    private final Grid<Visit> previous = new Grid<>();

    private final Binder<Visit> binder = new BeanValidationBinder<>(Visit.class);

    private Owner owner;
    private Pet pet;
    private Visit visit;

    public VisitEditorView(OwnerRepository owners) {
        this.owners = owners;

        petGrid.addColumn(Pet::getName).setCaption("Name");
        petGrid.addColumn(p -> p.getBirthDate() == null ? "" : OwnerDetailsView.DATE_FORMAT.format(p.getBirthDate()))
                .setCaption("Birth Date");
        petGrid.addColumn(p -> String.valueOf(p.getType())).setCaption("Type");
        petGrid.addColumn(p -> p.getOwner().getFullName()).setCaption("Owner");
        petGrid.setHeightByRows(1);
        petGrid.setWidth("100%");
        petGrid.setSelectionMode(Grid.SelectionMode.NONE);

        date.setId("date");
        date.setDateFormat("yyyy-MM-dd");
        description.setId("description");
        description.setWidth("420px");
        binder.forField(date).asRequired("is required").bind("date");
        binder.forField(description).asRequired("is required").bind("description");

        Button save = new Button("Add Visit", e -> save());
        save.setId("save-visit");
        save.addStyleName(ValoTheme.BUTTON_PRIMARY);
        Button cancel = new Button("Cancel", e -> Navigation.ownerDetails(owner.getId()));

        FormLayout form = new FormLayout(date, description, new HorizontalLayout(save, cancel));
        form.setMargin(false);

        previous.addColumn(v -> v.getDate() == null ? "" : OwnerDetailsView.DATE_FORMAT.format(v.getDate()))
                .setCaption("Date").setWidth(140);
        previous.addColumn(Visit::getDescription).setCaption("Description");
        previous.setWidth("100%");
        previous.setSelectionMode(Grid.SelectionMode.NONE);

        addComponents(title("New Visit"), subtitle("Pet"), petGrid, form, subtitle("Previous Visits"), previous);
    }

    @Override
    public void enter(ViewChangeEvent event) {
        String params = event.getParameters();
        owner = ViewParams.intAt(params, 0).flatMap(owners::findById)
                .orElseThrow(() -> new IllegalArgumentException("Owner not found: " + params));
        pet = ViewParams.intAt(params, 1).map(owner::getPet)
                .orElseThrow(() -> new IllegalArgumentException("Pet not found: " + params));
        visit = new Visit();

        petGrid.setItems(pet);
        previous.setItems(pet.getVisits());
        previous.setHeightByRows(Math.max(1, pet.getVisits().size()));
        binder.readBean(visit);
        description.focus();
    }

    private void save() {
        if (binder.writeBeanIfValid(visit)) {
            pet.addVisit(visit);
            owners.save(owner);
            Notification.show("Your visit has been booked", Notification.Type.TRAY_NOTIFICATION);
            Navigation.ownerDetails(owner.getId());
        } else {
            binder.validate();
        }
    }
}

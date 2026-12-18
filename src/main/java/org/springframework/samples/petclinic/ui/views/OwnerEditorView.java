package org.springframework.samples.petclinic.ui.views;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.BeanValidationBinder;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;

import org.springframework.samples.petclinic.owner.Owner;
import org.springframework.samples.petclinic.owner.OwnerRepository;
import org.springframework.samples.petclinic.ui.MainLayout;
import org.springframework.samples.petclinic.ui.Navigation;
import org.springframework.samples.petclinic.ui.Notifications;
import org.springframework.samples.petclinic.ui.ViewParams;
import org.springframework.samples.petclinic.system.Services;

/**
 * Create or update an owner. Parameters: {@code new} or {@code ownerId}.
 */
@Route(value = OwnerEditorView.VIEW_NAME + "/:params*", layout = MainLayout.class)
public class OwnerEditorView extends AbstractPetClinicView implements BeforeEnterObserver {

    public static final String VIEW_NAME = "owner-edit";

    private final OwnerRepository owners;

    private final TextField firstName = field("First Name", "firstName");
    private final TextField lastName = field("Last Name", "lastName");
    private final TextField address = field("Address", "address");
    private final TextField city = field("City", "city");
    private final TextField telephone = field("Telephone", "telephone");

    private final Binder<Owner> binder = new BeanValidationBinder<>(Owner.class);
    private final Button save = new Button();
    private Owner owner;

    /** The constructor Vaadin calls. */
    public OwnerEditorView() {
        this(Services.owners());
    }

    public OwnerEditorView(OwnerRepository owners) {
        this.owners = owners;
        binder.bindInstanceFields(this);

        save.setId("save-owner");
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        save.addClickShortcut(Key.ENTER);
        save.addClickListener(e -> save());
        Button cancel = new Button("Cancel", e -> {
            if (owner.isNew()) {
                Navigation.findOwners();
            } else {
                Navigation.ownerDetails(owner.getId());
            }
        });

        FormLayout form = new FormLayout(firstName, lastName, address, city, telephone,
                new HorizontalLayout(save, cancel));
        form.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1));
        form.setMaxWidth("320px");
        add(title("Owner"), form);
    }

    private static TextField field(String caption, String id) {
        TextField field = new TextField(caption);
        field.setId(id);
        field.setWidth("320px");
        return field;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        String parameters = parameters(event);
        if (ViewParams.isNewAt(parameters, 0)) {
            owner = new Owner();
        } else {
            owner = ViewParams.intAt(parameters, 0).flatMap(owners::findById)
                    .orElseThrow(() -> new IllegalArgumentException("Owner not found: " + parameters));
        }
        save.setText(owner.isNew() ? "Add Owner" : "Update Owner");
        binder.readBean(owner);
        firstName.focus();
    }

    private void save() {
        if (binder.writeBeanIfValid(owner)) {
            boolean created = owner.isNew();
            Owner saved = owners.save(owner);
            Notifications.tray(created ? "New Owner Created" : "Owner Values Updated");
            Navigation.ownerDetails(saved.getId());
        } else {
            binder.validate();
        }
    }
}

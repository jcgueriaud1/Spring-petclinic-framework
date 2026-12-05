package org.springframework.samples.petclinic.ui.views;

import com.vaadin.data.BeanValidationBinder;
import com.vaadin.data.Binder;
import com.vaadin.event.ShortcutAction.KeyCode;
import com.vaadin.navigator.ViewChangeListener.ViewChangeEvent;
import com.vaadin.spring.annotation.SpringView;
import com.vaadin.ui.Button;
import com.vaadin.ui.FormLayout;
import com.vaadin.ui.HorizontalLayout;
import com.vaadin.ui.Notification;
import com.vaadin.ui.TextField;
import com.vaadin.ui.themes.ValoTheme;

import org.springframework.samples.petclinic.owner.Owner;
import org.springframework.samples.petclinic.owner.OwnerRepository;
import org.springframework.samples.petclinic.ui.Navigation;
import org.springframework.samples.petclinic.ui.ViewParams;

/**
 * Create or update an owner. Parameters: {@code new} or {@code ownerId}.
 */
@SpringView(name = OwnerEditorView.VIEW_NAME)
public class OwnerEditorView extends AbstractPetClinicView {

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

    public OwnerEditorView(OwnerRepository owners) {
        this.owners = owners;
        binder.bindInstanceFields(this);

        save.setId("save-owner");
        save.addStyleName(ValoTheme.BUTTON_PRIMARY);
        save.setClickShortcut(KeyCode.ENTER);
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
        form.setMargin(false);
        addComponents(title("Owner"), form);
    }

    private static TextField field(String caption, String id) {
        TextField field = new TextField(caption);
        field.setId(id);
        field.setWidth("320px");
        return field;
    }

    @Override
    public void enter(ViewChangeEvent event) {
        if (ViewParams.isNewAt(event.getParameters(), 0)) {
            owner = new Owner();
        } else {
            owner = ViewParams.intAt(event.getParameters(), 0).flatMap(owners::findById)
                    .orElseThrow(() -> new IllegalArgumentException("Owner not found: " + event.getParameters()));
        }
        save.setCaption(owner.isNew() ? "Add Owner" : "Update Owner");
        binder.readBean(owner);
        firstName.focus();
    }

    private void save() {
        if (binder.writeBeanIfValid(owner)) {
            boolean created = owner.isNew();
            Owner saved = owners.save(owner);
            Notification.show(created ? "New Owner Created" : "Owner Values Updated",
                    Notification.Type.TRAY_NOTIFICATION);
            Navigation.ownerDetails(saved.getId());
        } else {
            binder.validate();
        }
    }
}

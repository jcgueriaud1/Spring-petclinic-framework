package org.springframework.samples.petclinic.ui.views;

import java.time.LocalDate;

import com.vaadin.data.BeanValidationBinder;
import com.vaadin.data.Binder;
import com.vaadin.event.ShortcutAction.KeyCode;
import com.vaadin.navigator.ViewChangeListener.ViewChangeEvent;
import com.vaadin.spring.annotation.SpringView;
import com.vaadin.ui.Button;
import com.vaadin.ui.ComboBox;
import com.vaadin.ui.DateField;
import com.vaadin.ui.FormLayout;
import com.vaadin.ui.HorizontalLayout;
import com.vaadin.ui.Label;
import com.vaadin.ui.Notification;
import com.vaadin.ui.TextField;
import com.vaadin.ui.themes.ValoTheme;

import org.springframework.samples.petclinic.owner.Owner;
import org.springframework.samples.petclinic.owner.OwnerRepository;
import org.springframework.samples.petclinic.owner.Pet;
import org.springframework.samples.petclinic.owner.PetType;
import org.springframework.samples.petclinic.ui.Navigation;
import org.springframework.samples.petclinic.ui.ViewParams;

/**
 * Create or update a pet. Parameters: {@code ownerId/new} or {@code ownerId/petId}.
 */
@SpringView(name = PetEditorView.VIEW_NAME)
public class PetEditorView extends AbstractPetClinicView {

    public static final String VIEW_NAME = "pet-edit";

    private final OwnerRepository owners;

    private final Label ownerName = new Label();
    private final TextField name = new TextField("Name");
    private final DateField birthDate = new DateField("Birth Date");
    private final ComboBox<PetType> type = new ComboBox<>("Type");

    private final Binder<Pet> binder = new BeanValidationBinder<>(Pet.class);
    private final Label title = title("Pet");
    private final Button save = new Button();

    private Owner owner;
    private Pet pet;

    public PetEditorView(OwnerRepository owners) {
        this.owners = owners;

        ownerName.setCaption("Owner");
        ownerName.setId("pet-owner");
        name.setId("name");
        name.setWidth("320px");
        birthDate.setId("birthDate");
        birthDate.setDateFormat("yyyy-MM-dd");
        birthDate.setPlaceholder("yyyy-MM-dd");
        birthDate.setRangeEnd(LocalDate.now());
        type.setId("type");
        type.setEmptySelectionAllowed(false);
        type.setTextInputAllowed(false);
        type.setItemCaptionGenerator(PetType::getName);

        binder.forField(name).asRequired("is required")
                .withValidator(this::isUniqueName, "is already in use")
                .bind("name");
        binder.forField(birthDate).asRequired("is required").bind("birthDate");
        binder.forField(type).asRequired("is required").bind("type");

        save.setId("save-pet");
        save.addStyleName(ValoTheme.BUTTON_PRIMARY);
        save.setClickShortcut(KeyCode.ENTER);
        save.addClickListener(e -> save());
        Button cancel = new Button("Cancel", e -> Navigation.ownerDetails(owner.getId()));

        FormLayout form = new FormLayout(ownerName, name, birthDate, type, new HorizontalLayout(save, cancel));
        form.setMargin(false);
        addComponents(title, form);
    }

    private boolean isUniqueName(String value) {
        if (value == null || owner == null) {
            return true;
        }
        Pet existing = owner.getPet(value.trim(), true);
        return existing == null || existing.equals(pet);
    }

    @Override
    public void enter(ViewChangeEvent event) {
        String params = event.getParameters();
        owner = ViewParams.intAt(params, 0).flatMap(owners::findById)
                .orElseThrow(() -> new IllegalArgumentException("Owner not found: " + params));
        if (ViewParams.isNewAt(params, 1)) {
            pet = new Pet();
        } else {
            pet = ViewParams.intAt(params, 1).map(owner::getPet)
                    .orElseThrow(() -> new IllegalArgumentException("Pet not found: " + params));
        }
        type.setItems(owners.findPetTypes());
        ownerName.setValue(owner.getFullName());
        title.setValue(pet.isNew() ? "New Pet" : "Edit Pet");
        save.setCaption(pet.isNew() ? "Add Pet" : "Update Pet");
        binder.readBean(pet);
        name.focus();
    }

    private void save() {
        if (binder.writeBeanIfValid(pet)) {
            boolean created = pet.isNew();
            if (created) {
                owner.addPet(pet);
            }
            owners.save(owner);
            Notification.show(created ? "New Pet has been Added" : "Pet details has been edited",
                    Notification.Type.TRAY_NOTIFICATION);
            Navigation.ownerDetails(owner.getId());
        } else {
            binder.validate();
        }
    }
}

package org.springframework.samples.petclinic.ui.views;

import java.time.LocalDate;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.Span;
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
import org.springframework.samples.petclinic.owner.PetType;
import org.springframework.samples.petclinic.ui.DateFields;
import org.springframework.samples.petclinic.ui.Labels;
import org.springframework.samples.petclinic.ui.MainLayout;
import org.springframework.samples.petclinic.ui.Navigation;
import org.springframework.samples.petclinic.ui.Notifications;
import org.springframework.samples.petclinic.ui.ViewParams;
import org.springframework.samples.petclinic.system.Services;

/**
 * Create or update a pet. Parameters: {@code ownerId/new} or {@code ownerId/petId}.
 */
@Route(value = PetEditorView.VIEW_NAME + "/:params*", layout = MainLayout.class)
public class PetEditorView extends AbstractPetClinicView implements BeforeEnterObserver {

    public static final String VIEW_NAME = "pet-edit";

    private final OwnerRepository owners;

    private final Span ownerName = Labels.label("");
    private final TextField name = new TextField("Name");
    private final DatePicker birthDate = DateFields.create("Birth Date");
    private final ComboBox<PetType> type = new ComboBox<>("Type");

    private final Binder<Pet> binder = new BeanValidationBinder<>(Pet.class);
    private final Span title = title("Pet");
    private final Button save = new Button();

    private Owner owner;
    private Pet pet;

    /** The constructor Vaadin calls. */
    public PetEditorView() {
        this(Services.owners());
    }

    public PetEditorView(OwnerRepository owners) {
        this.owners = owners;

        ownerName.setId("pet-owner");
        name.setId("name");
        name.setWidth("320px");
        birthDate.setId("birthDate");
        birthDate.setPlaceholder("yyyy-MM-dd");
        birthDate.setMax(LocalDate.now());
        type.setId("type");
        type.setItemLabelGenerator(PetType::getName);

        binder.forField(name).asRequired("is required")
                .withValidator(this::isUniqueName, "is already in use")
                .bind("name");
        binder.forField(birthDate).asRequired("is required").bind("birthDate");
        binder.forField(type).asRequired("is required").bind("type");

        save.setId("save-pet");
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        save.addClickShortcut(Key.ENTER);
        save.addClickListener(e -> save());
        Button cancel = new Button("Cancel", e -> Navigation.ownerDetails(owner.getId()));

        FormLayout form = new FormLayout();
        form.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1));
        form.setMaxWidth("320px");
        form.addFormItem(ownerName, "Owner");
        form.add(name, birthDate, type, new HorizontalLayout(save, cancel));
        add(title, form);
    }

    private boolean isUniqueName(String value) {
        if (value == null || owner == null) {
            return true;
        }
        Pet existing = owner.getPet(value.trim(), true);
        return existing == null || existing.equals(pet);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        String params = parameters(event);
        owner = ViewParams.intAt(params, 0).flatMap(owners::findById)
                .orElseThrow(() -> new IllegalArgumentException("Owner not found: " + params));
        if (ViewParams.isNewAt(params, 1)) {
            pet = new Pet();
        } else {
            pet = ViewParams.intAt(params, 1).map(owner::getPet)
                    .orElseThrow(() -> new IllegalArgumentException("Pet not found: " + params));
        }
        type.setItems(owners.findPetTypes());
        ownerName.setText(owner.getFullName());
        title.setText(pet.isNew() ? "New Pet" : "Edit Pet");
        save.setText(pet.isNew() ? "Add Pet" : "Update Pet");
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
            Notifications.tray(created ? "New Pet has been Added" : "Pet details has been edited");
            Navigation.ownerDetails(owner.getId());
        } else {
            binder.validate();
        }
    }
}

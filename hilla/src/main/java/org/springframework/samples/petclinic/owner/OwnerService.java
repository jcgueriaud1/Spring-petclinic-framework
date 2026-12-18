package org.springframework.samples.petclinic.owner;

import com.vaadin.flow.server.auth.AnonymousAllowed;
import com.vaadin.hilla.BrowserCallable;
import com.vaadin.hilla.exception.EndpointValidationException;
import com.vaadin.hilla.exception.EndpointValidationException.ValidationErrorData;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;
import org.springframework.transaction.annotation.Transactional;

/**
 * What the owner views call: find, show and save owners, their pets and their visits. Hilla validates the forms'
 * values on the server with their Bean Validation constraints, and the generated form models check the same
 * constraints in the browser.
 */
@BrowserCallable
@AnonymousAllowed
public class OwnerService {

    /** A row of the Find owners grid. */
    public record OwnerRow(int id, String name, String sortName, String address, String city, String telephone,
            String pets) {
    }

    /** An owner with the owner's pets, by name, and each pet's visits. */
    public record OwnerDetails(int id, String firstName, String lastName, String address, String city,
            String telephone, List<PetDetails> pets) {
    }

    public record PetDetails(int id, String name, LocalDate birthDate, String type, List<VisitRow> visits) {
    }

    public record VisitRow(LocalDate date, String description) {
    }

    /** The owner form; no id for a new owner. */
    public record OwnerForm(@Nullable Integer id, @NotBlank String firstName, @NotBlank String lastName,
            @NotBlank String address, @NotBlank String city,
            @NotBlank @Digits(fraction = 0, integer = 10) String telephone) {
    }

    /** The pet form; no id for a new pet. The date picker and the combo box start empty. */
    public record PetForm(@Nullable Integer id, @NotBlank(message = "is required") String name,
            @NotNull(message = "is required") @PastOrPresent(message = "Date is out of allowed range")
            @Nullable LocalDate birthDate,
            @NotBlank(message = "is required") String type) {
    }

    public record VisitForm(@NotNull(message = "is required") @Nullable LocalDate date,
            @NotBlank(message = "is required") String description) {
    }

    private final OwnerRepository owners;

    public OwnerService(OwnerRepository owners) {
        this.owners = owners;
    }

    /** The owners whose last name starts with {@code lastName}, ignoring case: all of them for an empty one. */
    public List<OwnerRow> find(String lastName) {
        return owners.findByLastName(lastName.strip()).stream().map(owner -> new OwnerRow(owner.id(),
                owner.firstName() + " " + owner.lastName(), owner.lastName() + " " + owner.firstName(),
                owner.address(), owner.city(), owner.telephone(),
                String.join(", ", owner.pets().stream().map(PetDetails::name).toList()))).toList();
    }

    public @Nullable OwnerDetails get(int id) {
        return owners.findById(id).orElse(null);
    }

    /** Saves the owner; returns the owner's id. */
    public int save(@Valid OwnerForm owner) {
        return owners.save(owner);
    }

    public List<String> petTypes() {
        return owners.petTypes();
    }

    /** Saves the owner's pet. Another of the owner's pets can't have the same name. */
    @Transactional
    public void savePet(int ownerId, @Valid PetForm pet) {
        OwnerDetails owner = owners.findById(ownerId)
                .orElseThrow(() -> new IllegalArgumentException("No owner " + ownerId));
        boolean taken = owner.pets().stream().anyMatch(other -> other.name().equalsIgnoreCase(pet.name().strip())
                && !Objects.equals(other.id(), pet.id()));
        if (taken) {
            // shown on the form's name field
            throw new EndpointValidationException(new ValidationErrorData("is already in use", "name"));
        }
        owners.savePet(ownerId, pet);
    }

    public void addVisit(int petId, @Valid VisitForm visit) {
        owners.addVisit(petId, visit);
    }
}

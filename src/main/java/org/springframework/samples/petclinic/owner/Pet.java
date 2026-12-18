package org.springframework.samples.petclinic.owner;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;

import org.springframework.samples.petclinic.model.NamedEntity;

/**
 * Simple business object representing a pet.
 */
public class Pet extends NamedEntity {

    @NotNull
    @PastOrPresent
    private LocalDate birthDate;

    @NotNull
    private PetType type;

    private Owner owner;

    private Set<Visit> visits = new LinkedHashSet<>();

    public LocalDate getBirthDate() {
        return this.birthDate;
    }

    public void setBirthDate(LocalDate birthDate) {
        this.birthDate = birthDate;
    }

    public PetType getType() {
        return this.type;
    }

    public void setType(PetType type) {
        this.type = type;
    }

    public Owner getOwner() {
        return this.owner;
    }

    void setOwner(Owner owner) {
        this.owner = owner;
    }

    /**
     * Visits of this pet, most recent first.
     */
    public List<Visit> getVisits() {
        List<Visit> sorted = new ArrayList<>(visits);
        sorted.sort(Comparator.comparing(Visit::getDate, Comparator.nullsLast(Comparator.reverseOrder())));
        return sorted;
    }

    public void addVisit(Visit visit) {
        this.visits.add(visit);
        visit.setPet(this);
    }
}

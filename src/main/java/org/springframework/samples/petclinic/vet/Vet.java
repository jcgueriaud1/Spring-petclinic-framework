package org.springframework.samples.petclinic.vet;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.samples.petclinic.model.Person;

/**
 * Simple JavaBean domain object representing a veterinarian.
 */
public class Vet extends Person {

    private Set<Specialty> specialties = new HashSet<>();

    public List<Specialty> getSpecialties() {
        List<Specialty> sorted = new ArrayList<>(specialties);
        sorted.sort(Comparator.comparing(Specialty::getName));
        return sorted;
    }

    public int getNrOfSpecialties() {
        return specialties.size();
    }

    public void addSpecialty(Specialty specialty) {
        specialties.add(specialty);
    }

    /**
     * Comma separated specialties, or "none".
     */
    public String getSpecialtiesAsText() {
        if (specialties.isEmpty()) {
            return "none";
        }
        return getSpecialties().stream().map(Specialty::getName).collect(Collectors.joining(", "));
    }
}

package org.springframework.samples.petclinic.system;

import java.util.Objects;

import org.springframework.samples.petclinic.owner.OwnerRepository;
import org.springframework.samples.petclinic.vet.VetRepository;

/**
 * The application's services, created once at startup ({@link #init}). Views get them from here: Vaadin creates
 * views with their no-argument constructors.
 */
public final class Services {

    private static volatile OwnerRepository owners;
    private static volatile VetRepository vets;

    private Services() {
    }

    public static void init(Database database) {
        owners = new OwnerRepository(database);
        vets = new VetRepository(database);
    }

    public static OwnerRepository owners() {
        return Objects.requireNonNull(owners, "Services.init was not called");
    }

    public static VetRepository vets() {
        return Objects.requireNonNull(vets, "Services.init was not called");
    }
}

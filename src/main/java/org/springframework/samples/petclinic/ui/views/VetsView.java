package org.springframework.samples.petclinic.ui.views;

import java.util.Collection;

import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;

import org.springframework.samples.petclinic.ui.MainLayout;
import org.springframework.samples.petclinic.vet.Vet;
import org.springframework.samples.petclinic.vet.VetRepository;
import org.springframework.samples.petclinic.system.Services;

/**
 * Lists the veterinarians and their specialties.
 */
@Route(value = VetsView.VIEW_NAME, layout = MainLayout.class)
public class VetsView extends AbstractPetClinicView implements BeforeEnterObserver {

    public static final String VIEW_NAME = "vets";

    private final VetRepository vets;
    private final Grid<Vet> grid = new Grid<>();

    /** The constructor Vaadin calls. */
    public VetsView() {
        this(Services.vets());
    }

    public VetsView(VetRepository vets) {
        this.vets = vets;
        grid.setId("vets-grid");
        grid.addColumn(Vet::getFullName).setHeader("Name")
                .setComparator((a, b) -> a.getLastName().compareToIgnoreCase(b.getLastName()));
        grid.addColumn(Vet::getSpecialtiesAsText).setHeader("Specialties");
        grid.setWidthFull();
        grid.setSelectionMode(Grid.SelectionMode.NONE);
        grid.setAllRowsVisible(true);
        add(title("Veterinarians"), grid);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        Collection<Vet> all = vets.findAll();
        grid.setItems(all);
    }
}

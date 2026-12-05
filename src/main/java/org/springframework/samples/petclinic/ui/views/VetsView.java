package org.springframework.samples.petclinic.ui.views;

import com.vaadin.navigator.ViewChangeListener.ViewChangeEvent;
import com.vaadin.spring.annotation.SpringView;
import com.vaadin.ui.Grid;

import org.springframework.samples.petclinic.vet.Vet;
import org.springframework.samples.petclinic.vet.VetRepository;

/**
 * Lists the veterinarians and their specialties.
 */
@SpringView(name = VetsView.VIEW_NAME)
public class VetsView extends AbstractPetClinicView {

    public static final String VIEW_NAME = "vets";

    private final VetRepository vets;
    private final Grid<Vet> grid = new Grid<>();

    public VetsView(VetRepository vets) {
        this.vets = vets;
        grid.setId("vets-grid");
        grid.addColumn(Vet::getFullName).setCaption("Name")
                .setComparator((a, b) -> a.getLastName().compareToIgnoreCase(b.getLastName()));
        grid.addColumn(Vet::getSpecialtiesAsText).setCaption("Specialties");
        grid.setWidth("100%");
        grid.setSelectionMode(Grid.SelectionMode.NONE);
        addComponents(title("Veterinarians"), grid);
    }

    @Override
    public void enter(ViewChangeEvent event) {
        grid.setItems(vets.findAll());
        grid.setHeightByRows(Math.max(1, vets.findAll().size()));
    }
}

package org.springframework.samples.petclinic.ui;

import com.vaadin.flow.component.UI;

import org.springframework.samples.petclinic.ui.views.FindOwnersView;
import org.springframework.samples.petclinic.ui.views.OwnerDetailsView;
import org.springframework.samples.petclinic.ui.views.OwnerEditorView;
import org.springframework.samples.petclinic.ui.views.PetEditorView;
import org.springframework.samples.petclinic.ui.views.VisitEditorView;

/**
 * Type-safe-ish navigation shortcuts between PetClinic views, by path.
 */
public final class Navigation {

    private Navigation() {
    }

    public static void go(String path) {
        UI.getCurrent().navigate(path);
    }

    public static void findOwners() {
        go(FindOwnersView.VIEW_NAME);
    }

    public static void ownerDetails(Integer ownerId) {
        go(OwnerDetailsView.VIEW_NAME + "/" + ownerId);
    }

    public static void newOwner() {
        go(OwnerEditorView.VIEW_NAME + "/new");
    }

    public static void editOwner(Integer ownerId) {
        go(OwnerEditorView.VIEW_NAME + "/" + ownerId);
    }

    public static void newPet(Integer ownerId) {
        go(PetEditorView.VIEW_NAME + "/" + ownerId + "/new");
    }

    public static void editPet(Integer ownerId, Integer petId) {
        go(PetEditorView.VIEW_NAME + "/" + ownerId + "/" + petId);
    }

    public static void newVisit(Integer ownerId, Integer petId) {
        go(VisitEditorView.VIEW_NAME + "/" + ownerId + "/" + petId);
    }
}

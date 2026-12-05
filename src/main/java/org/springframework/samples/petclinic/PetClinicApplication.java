package org.springframework.samples.petclinic;

import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Viewport;
import com.vaadin.flow.theme.lumo.Lumo;
import com.vaadin.flow.component.dependency.StyleSheet;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * PetClinic Spring Boot application with a Vaadin user interface. Also the application shell: the Lumo theme, the
 * PetClinic styles and the viewport.
 */
@SpringBootApplication
@StyleSheet(Lumo.STYLESHEET)
@StyleSheet("styles/petclinic.css")
@Viewport("width=device-width, initial-scale=1")
public class PetClinicApplication implements AppShellConfigurator {

    public static void main(String[] args) {
        SpringApplication.run(PetClinicApplication.class, args);
    }
}

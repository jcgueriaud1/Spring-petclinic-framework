package org.springframework.samples.petclinic;

import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Viewport;
import com.vaadin.flow.theme.lumo.Lumo;
import com.vaadin.flow.component.dependency.StyleSheet;

import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ImportRuntimeHints;

/**
 * PetClinic Spring Boot application with a Vaadin user interface. Also the application shell: the Lumo theme, the
 * PetClinic styles and the viewport.
 */
@SpringBootApplication
@ImportRuntimeHints(PetClinicApplication.Hints.class)
@StyleSheet(Lumo.STYLESHEET)
@StyleSheet("styles/petclinic.css")
@Viewport("width=device-width, initial-scale=1")
public class PetClinicApplication implements AppShellConfigurator {

    public static void main(String[] args) {
        SpringApplication.run(PetClinicApplication.class, args);
    }

    /** For a native image: the database scripts, which Spring Boot only includes under their default names. */
    static class Hints implements RuntimeHintsRegistrar {
        @Override
        public void registerHints(RuntimeHints hints, ClassLoader classLoader) {
            hints.resources().registerPattern("db/h2/*.sql");
        }
    }
}

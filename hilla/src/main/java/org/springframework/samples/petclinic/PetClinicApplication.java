package org.springframework.samples.petclinic;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Viewport;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.theme.lumo.Lumo;
import com.vaadin.hilla.exception.EndpointValidationException.ValidationErrorData;

import org.jspecify.annotations.Nullable;
import org.springframework.aot.hint.MemberCategory;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ImportRuntimeHints;

/**
 * PetClinic with Hilla: the views are React components in src/main/frontend/views, built into the jar; the server
 * only answers their calls to {@link org.springframework.samples.petclinic.owner.OwnerService} and
 * {@link org.springframework.samples.petclinic.vet.VetService}. The page loads Lumo and the PetClinic look, as the
 * Flow application does.
 */
@SpringBootApplication
@ImportRuntimeHints(PetClinicApplication.NativeHints.class)
@StyleSheet(Lumo.STYLESHEET)
@StyleSheet("styles/petclinic.css")
@PageTitle("PetClinic :: a Spring Framework demonstration")
@Viewport("width=device-width, initial-scale=1")
public class PetClinicApplication implements AppShellConfigurator {

    public static void main(String[] args) {
        SpringApplication.run(PetClinicApplication.class, args);
    }

    /**
     * For the native image: the database scripts, the images and styles the page links, and the getters of the
     * validation errors a service sends (Hilla registers none: the browser would get empty errors).
     */
    static class NativeHints implements RuntimeHintsRegistrar {

        @Override
        public void registerHints(RuntimeHints hints, @Nullable ClassLoader classLoader) {
            hints.resources().registerPattern("db/h2/*.sql").registerPattern("META-INF/resources/**");
            hints.reflection().registerType(ValidationErrorData.class, MemberCategory.INVOKE_PUBLIC_METHODS);
        }
    }
}

package org.springframework.samples.petclinic;

import java.io.File;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.Set;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Viewport;
import com.vaadin.flow.di.LookupInitializer;
import com.vaadin.flow.server.VaadinServlet;
import com.vaadin.flow.server.startup.ErrorNavigationTargetInitializer;
import com.vaadin.flow.server.startup.LookupServletContainerInitializer;
import com.vaadin.flow.server.startup.RouteRegistryInitializer;
import com.vaadin.flow.server.startup.VaadinAppShellInitializer;
import com.vaadin.flow.theme.lumo.Lumo;

import org.apache.catalina.Context;
import org.apache.catalina.LifecycleException;
import org.apache.catalina.Wrapper;
import org.apache.catalina.connector.Connector;
import org.apache.catalina.session.StandardManager;
import org.apache.catalina.startup.Tomcat;

import org.springframework.samples.petclinic.system.Database;
import org.springframework.samples.petclinic.system.Services;
import org.springframework.samples.petclinic.system.StaticResourceServlet;
import org.springframework.samples.petclinic.ui.views.CrashView;
import org.springframework.samples.petclinic.ui.views.ErrorView;
import org.springframework.samples.petclinic.ui.views.FindOwnersView;
import org.springframework.samples.petclinic.ui.views.NotFoundView;
import org.springframework.samples.petclinic.ui.views.OwnerDetailsView;
import org.springframework.samples.petclinic.ui.views.OwnerEditorView;
import org.springframework.samples.petclinic.ui.views.PetEditorView;
import org.springframework.samples.petclinic.ui.views.VetsView;
import org.springframework.samples.petclinic.ui.views.VisitEditorView;
import org.springframework.samples.petclinic.ui.views.WelcomeView;

/**
 * The PetClinic application: Vaadin on an embedded Tomcat, without a dependency injection container. Also the
 * application shell: the Lumo theme, the PetClinic styles and the viewport.
 * <p>
 * Vaadin's servlet container initializers get their classes from this class instead of from a class path scan:
 * startup reads no jar, and the application runs as a native image. A new view must be added to {@link #ROUTES}.
 * <p>
 * Arguments: {@code --server.port=8080} (or the {@code PORT} environment variable). Other arguments are ignored.
 */
@StyleSheet(Lumo.STYLESHEET)
@StyleSheet("styles/petclinic.css")
@Viewport("width=device-width, initial-scale=1")
public class PetClinicApplication implements AppShellConfigurator {

    static final Set<Class<?>> ROUTES = Set.of(WelcomeView.class, FindOwnersView.class, OwnerDetailsView.class,
            OwnerEditorView.class, PetEditorView.class, VisitEditorView.class, VetsView.class, CrashView.class);

    static final Set<Class<?>> ERROR_VIEWS = Set.of(ErrorView.class, NotFoundView.class);

    public static void main(String[] args) throws Exception {
        start(port(args)).await();
    }

    /** A running application. */
    public record Server(Tomcat tomcat, Database database) {

        public int port() {
            return tomcat.getConnector().getLocalPort();
        }

        public void await() {
            tomcat.getServer().await();
        }

        public void stop() throws LifecycleException {
            tomcat.stop();
            tomcat.destroy();
            database.close();
        }
    }

    /** Starts the application on the port (0: any free port). */
    public static Server start(int port) throws Exception {
        Database database = Database.inMemory("petclinic");
        Services.init(database);

        Tomcat tomcat = new Tomcat();
        File base = Files.createTempDirectory("petclinic-tomcat").toFile();
        base.deleteOnExit();
        tomcat.setBaseDir(base.getAbsolutePath());
        Connector connector = new Connector();
        connector.setPort(port);
        tomcat.setConnector(connector);

        Context context = tomcat.addContext("", base.getAbsolutePath());
        Tomcat.addDefaultMimeTypeMappings(context);
        StandardManager sessions = new StandardManager();
        sessions.setPathname(null); // no sessions written to disk on stop
        context.setManager(sessions);

        // the default LookupInitializer: Vaadin's own implementations of its services
        context.addServletContainerInitializer(new LookupServletContainerInitializer(),
                new HashSet<>(Set.of(LookupInitializer.class)));
        context.addServletContainerInitializer(new RouteRegistryInitializer(), new HashSet<>(ROUTES));
        context.addServletContainerInitializer(new ErrorNavigationTargetInitializer(), new HashSet<>(ERROR_VIEWS));
        context.addServletContainerInitializer(new VaadinAppShellInitializer(),
                new HashSet<>(Set.of(PetClinicApplication.class)));

        Wrapper vaadin = Tomcat.addServlet(context, "vaadin", new VaadinServlet());
        vaadin.setAsyncSupported(true);
        vaadin.setLoadOnStartup(1);
        vaadin.addInitParameter("heartbeatInterval", "60");
        vaadin.addInitParameter("closeIdleSessions", "false");
        context.addServletMappingDecoded("/*", "vaadin");

        Tomcat.addServlet(context, "static", new StaticResourceServlet());
        context.addServletMappingDecoded("/styles/*", "static");
        context.addServletMappingDecoded("/img/*", "static");
        context.addServletMappingDecoded("/lumo/*", "static");

        tomcat.start();
        return new Server(tomcat, database);
    }

    static int port(String[] args) {
        for (String arg : args) {
            if (arg.startsWith("--server.port=")) {
                return Integer.parseInt(arg.substring("--server.port=".length()));
            }
        }
        String env = System.getenv("PORT");
        return env == null || env.isBlank() ? 8080 : Integer.parseInt(env);
    }
}

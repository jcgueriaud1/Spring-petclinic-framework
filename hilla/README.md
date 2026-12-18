# PetClinic with Hilla

The Vaadin PetClinic rewritten with [Hilla](https://vaadin.com/hilla): the views are React components that run in the
browser, on the same Vaadin web components (`@vaadin/react-components`) and the same Lumo theme as the Flow
application; the server holds no UI state and only answers the views' calls to two Spring services. As the Rust
version does, it keeps the Flow application's paths, texts, ids and CSS classes, so the Parity Check suite
(`src/test/java/.../parity`) runs on it unchanged: 29 tests of 7 classes pass.

## Stack

| Layer | Technology |
|---|---|
| Server | Spring Boot 4.2, Vaadin 25.4 with Hilla, on embedded Tomcat |
| Services | `OwnerService` and `VetService`, `@BrowserCallable`: Hilla generates their TypeScript clients and form models |
| Database | H2 in memory, plain SQL with Spring's `JdbcClient` |
| Views | React 19 with Hilla's file router (`src/main/frontend/views`), built by Vite into the jar |
| Forms | Hilla's `useForm` on the generated models: the services' Bean Validation constraints run in the browser, and again on the server |

A navigation is a client-side route change: the browser loads the application once, then each view fetches its data
with one service call, as JSON.

## Running

```bash
mvn package                  # also generates the TypeScript clients and builds the frontend
java -jar target/spring-petclinic-hilla-1.0.0-SNAPSHOT.jar
```

Then open http://localhost:8080. The Parity Check suite runs from the repository's root against it:

```bash
mvn test -Pparity-flow -Dparity
```

## Layout

```
src/main/java/.../petclinic/
├── PetClinicApplication.java   Spring Boot application and app shell: page title, Lumo and petclinic.css
├── owner/OwnerService.java     owners, pets and visits: what the views call, with the forms' constraints
├── owner/OwnerRepository.java  plain SQL
└── vet/VetService.java         the veterinarians, read once
src/main/frontend/
├── connect-client.ts           the services' client; counts the calls in flight for the UI tests
├── components/ui.tsx           labels, notifications, ISO dates
└── views/                      one file per route: owners.tsx is /owners, owner/{id}.tsx is /owner/:id
    ├── @layout.tsx             the navbar, and the error view for a view that fails
    └── {...path}.tsx           any other path: page not found
```

Two details of the build:

- `start-class` in `pom.xml`: Hilla finds the `@BrowserCallable` services by starting the application in Spring AOT
  mode, and needs its main class for that;
- `connect-client.ts` registers an entry in `window.Vaadin.Flow.clients`, which the UI tests' driver reads to wait
  for the server after each action, as it does for a Flow application. Hilla registers none.

## Native image

With GraalVM 25 (`JAVA_HOME` pointing to it):

```bash
mvn -Pnative -DskipTests package native:compile-no-fork    # about 5 minutes
target/spring-petclinic-hilla -Xmx64m
```

Spring AOT does most of the work. `PetClinicApplication.NativeHints` adds what it can't see: the database scripts,
`META-INF/resources`, and the getters of Hilla's `ValidationErrorData`, without which a service's validation errors
reach the browser empty.

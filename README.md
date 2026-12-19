# Spring PetClinic — Vaadin edition

A fork of the classic [Spring PetClinic](https://github.com/spring-projects/spring-petclinic) sample.
It keeps the domain model, the database schema and the sample data, and replaces the Thymeleaf/Spring MVC
front end with a server-side **Vaadin** UI. The UI was written in Vaadin 8; on this branch it is migrated to
**Vaadin 25 (Flow)**, as a Parity Migration ([Parity Check](#parity-check)). The Vaadin 8 application is on `main`.

![Find owners](docs/find-owners.png)

## Stack

| Layer      | Technology                                             |
|------------|--------------------------------------------------------|
| UI         | Vaadin 25 (Flow, Lumo theme, `@Route`)                 |
| Server     | Embedded Tomcat 11, started by `PetClinicApplication` (no Spring) |
| Backend    | Plain JDBC (`system/Database`), Hibernate Validator    |
| Database   | H2 in-memory, loaded from `db/h2/schema.sql` + `data.sql` |
| Java       | 21 or newer; GraalVM 25 for the native image           |

The application has no dependency injection container: `PetClinicApplication` creates the database and the
repositories (`system/Services`), registers Vaadin's servlet container initializers with the route classes
(no class path scan) and starts Tomcat. Views get the repositories from `Services` in their no-argument
constructor. A new view must be added to `PetClinicApplication.ROUTES`.

## Running

```bash
mvn package
java -jar target/spring-petclinic-vaadin-1.0.0-SNAPSHOT.jar      # its dependencies are in target/lib
```

Then open <http://localhost:8080> (`--server.port=8081` or the `PORT` environment variable for another port).
Every build is a production build (Vaadin's frontend bundle is built by `mvn package`): there is no development
mode server and no hot reload.

Any Maven build resolves the Parity Check suite's dependencies, so install the Unified API first:
[The Unified API is a local SNAPSHOT build](#the-unified-api-is-a-local-snapshot-build).

`scripts/run-optimized.sh` runs the build with a smaller footprint: a class data sharing archive (trained on the
first run) and Serial GC with a 128 MB heap.

### Native image

With GraalVM 25 (`JAVA_HOME` pointing to it):

```bash
mvn clean -Pnative -DskipTests package native:compile-no-fork    # about 4 minutes, 10 GB of memory
target/spring-petclinic-vaadin -Xmx64m
```

It starts in under 0.1 s and stays around 80 MB idle and 100 MB under load. The image is built for size (`-Os`, an
88 MB binary that maps about 57 MB of code) and leaves out Flow's push (Atmosphere) and the Aura theme, which the
application doesn't use. That costs speed: about 300 page views/s with 16 users on 4 cores, against 430 with `-O2`
and `-Xmx128m` (110 MB idle, 140 MB under load). For speed, build with `-Dnative.optimization=-O2` and run with a larger
heap.

`src/main/resources/META-INF/native-image/.../vaadin-flow/reachability-metadata.json`
lists what the image needs to keep for reflection and as resources: recorded with GraalVM's tracing agent while the
Parity Check ran (`java -agentlib:native-image-agent=config-output-dir=... -jar ...`), plus all the declared methods
of the renderer classes (LitRenderer looks up `getTemplateExpression` with `getDeclaredMethods`), the fields and
methods of the application's classes (Binder), the database scripts and `META-INF/resources`. Record it again after
adding views or forms.

The screenshots show the Vaadin 8 application.

## Project layout

```
src/main/java/org/springframework/samples/petclinic
├── PetClinicApplication.java   starts Tomcat and Vaadin; the Vaadin application shell
├── model/        BaseEntity, NamedEntity, Person
├── owner/        Owner, Pet, PetType, Visit, OwnerRepository
├── vet/          Vet, Specialty, VetRepository
├── system/       Database (JDBC helpers), Services, StaticResourceServlet
└── ui/
    ├── MainLayout.java         navbar and the view area
    ├── Navigation.java         navigation shortcuts between views
    ├── ViewParams.java         parsing of "ownerId/petId" style path parameters
    ├── Labels, DateFields, Notifications   Vaadin 8 components, migrated for parity
    └── views/                  one class per screen, the error view and the not-found view
src/main/resources
├── META-INF/native-image/       reachability metadata for the native image
├── db/h2/                      schema and sample data
└── META-INF/resources/         styles/petclinic.css and img/
```

## Tests

```bash
mvn test
```

- `OwnerRepositoryTests`: JDBC queries and saves of pets and visits
- `PetClinicApplicationTests`: starts the whole application on a free port and checks the Vaadin bootstrap page
  and the stylesheet
- `ViewParamsTests`: path parameter parsing

## Parity Check

The application is migrated from Vaadin 8 (`main`) to Vaadin 25 (Flow) as a *Parity Migration*: the migrated
application keeps the texts, ids and paths of the Vaadin 8 one, so that one suite of Unified UI Tests passes,
unchanged, on both. The suite is in
`src/test/java/org/springframework/samples/petclinic/parity`; every class is marked `@ParityCheck`. It follows the
[Parity Check guide](https://github.com/parttio/unified-testing-tool/blob/main/docs/guide/parity-check.md) of the
Unified API. The Vaadin 8 application serves on 8088, the migrated one on 8080.

### The Unified API is a local SNAPSHOT build

The suite uses `unified-test-bom` **0.1.0-SNAPSHOT**, which is not published to any Maven repository. Install it
into your local Maven repository from a build of
[unified-testing-tool](https://github.com/parttio/unified-testing-tool)'s `main` before running the suite (or any
Maven build of this project, which resolves the suite's dependencies too):

```bash
git clone https://github.com/parttio/unified-testing-tool
mvn -f unified-testing-tool/pom.xml install -DskipTests
```

### Running it

The applications run outside the tests. A plain `mvn test` runs the unit tests only, never the suite.

```bash
# the Vaadin 8 application, from main, on http://localhost:8088 (#! navigation)
git worktree add ../petclinic-vaadin8 main
(cd ../petclinic-vaadin8 && mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8088) &
# the migrated application, on http://localhost:8080
mvn package -DskipTests && java -jar target/spring-petclinic-vaadin-1.0.0-SNAPSHOT.jar &

mvn test -Pparity-vaadin8 -Dvaadin.testing.evidence-dir=target/evidence-vaadin8
mvn test -Pparity-flow -Dparity -Dvaadin.testing.evidence-dir=target/evidence-flow
```

- `-Pparity-vaadin8` runs the suite on the Vaadin 8 Testing Tool (TestBench 5.4, Chrome). TestBench 5.4 needs a
  TestBench licence key in `~/.vaadin/offlineKey` (or in the `VAADIN_OFFLINE_KEY` environment variable), and a
  ChromeDriver that matches the installed Chrome.
- `-Pparity-flow -Dparity` runs the suite on the migrated application at <http://localhost:8080>, through
  Playwright; add `-Dvaadin.testing.tool=selenium` for Selenium (TestBench 25). `parity-flow` is active by default
  and `-Pparity-vaadin8` turns it off: TestBench 5.4 and TestBench 25 can't share a classpath. To use an installed
  Chromium rather than the one Playwright downloads, add `-Dvaadin.testing.playwright.executable=<path>`.
- The workflow `.github/workflows/parity-check.yml` does the same on GitHub Actions, with the key in the
  `VAADIN_OFFLINE_KEY` secret.

## Rust

`rust/` is this application migrated to Rust: Axum on the server, the same Vaadin web components and Lumo theme in
the browser. It is a Parity Migration too: the whole Parity Check suite passes on it, unchanged. See
[rust/README.md](rust/README.md).

`rust-htmx/` is the same Rust application with htmx: moving between views and saving swap the next page into the
current one instead of reloading it. See [rust-htmx/README.md](rust-htmx/README.md).

## Hilla

`hilla/` is this application with Hilla: React views in the browser, on the same Vaadin web components and Lumo
theme, calling two Spring services. The whole Parity Check suite passes on it too, on the JVM and as a native image.
See [hilla/README.md](hilla/README.md).

## License

The original Spring PetClinic is released under the Apache License 2.0; this fork keeps that license.

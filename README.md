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
| Integration| Vaadin Spring Boot starter                             |
| Backend    | Spring Boot 4.2, JdbcClient, Hibernate Validator       |
| Database   | H2 in-memory, loaded from `db/h2/schema.sql` + `data.sql` |
| Java       | 21 or newer                                            |

## Running

```bash
mvn spring-boot:run
# or
mvn package && java -jar target/spring-petclinic-vaadin-1.0.0-SNAPSHOT.jar
```

Then open <http://localhost:8080>. The H2 console is at <http://localhost:8080/h2-console>
(JDBC URL `jdbc:h2:mem:petclinic`).

Any Maven build resolves the Parity Check suite's dependencies, so install the Unified API first:
[The Unified API is a local SNAPSHOT build](#the-unified-api-is-a-local-snapshot-build).

### Production build

```bash
mvn clean package -Pproduction
java -jar target/spring-petclinic-vaadin-1.0.0-SNAPSHOT.jar --spring.profiles.active=prod
```

The `production` profile builds Vaadin's production bundle.

`scripts/run-optimized.sh` runs that build with a smaller footprint: an extracted jar, a class data sharing
archive (trained on the first run) and Serial GC with a 128 MB heap.

### Native image

With GraalVM 25 (`JAVA_HOME` pointing to it):

```bash
mvn clean -Pproduction,native -DskipTests native:compile     # about 5 minutes, 10 GB of memory
target/spring-petclinic-vaadin -Xmx128m --spring.profiles.active=prod
```

`src/main/resources/META-INF/native-image/.../vaadin-flow/reachability-metadata.json` holds what Spring's AOT
processing doesn't find: recorded with GraalVM's tracing agent while the Parity Check ran
(`java -agentlib:native-image-agent=config-output-dir=... -jar ...`), plus all the declared methods of the
renderer classes (LitRenderer looks up `getTemplateExpression` with `getDeclaredMethods`) and the fields and
methods of the application's classes (Binder). Re-record it after adding views or forms.

## Features

The screens match the original application, at the same paths:

| Screen           | Path                       | Notes |
|------------------|----------------------------|-------|
| Welcome          | *(empty)*                  | |
| Find owners      | `owners`                   | Search by last name prefix. Empty search lists everyone; a single match opens the owner. |
| Owner details    | `owner/{ownerId}`          | Owner info, pets and their visits |
| Add / edit owner | `owner-edit/{new\|ownerId}` | Bean Validation through `BeanValidationBinder` |
| Add / edit pet   | `pet-edit/{ownerId}/{new\|petId}` | Unique pet name per owner, birth date not in the future |
| Add visit        | `visit-new/{ownerId}/{petId}` | Shows previous visits |
| Veterinarians    | `vets`                     | Cached with Spring Cache |
| Error            | `oups`                     | Throws on purpose to show the error view |

![Owner details](docs/owner-details.png)

The screenshots show the Vaadin 8 application.

## Project layout

```
src/main/java/org/springframework/samples/petclinic
├── PetClinicApplication.java   Spring Boot application and Vaadin application shell
├── model/        BaseEntity, NamedEntity, Person
├── owner/        Owner, Pet, PetType, Visit, OwnerRepository
├── vet/          Vet, Specialty, VetRepository
├── system/       cache configuration
└── ui/
    ├── MainLayout.java         navbar and the view area
    ├── Navigation.java         navigation shortcuts between views
    ├── ViewParams.java         parsing of "ownerId/petId" style path parameters
    ├── Labels, DateFields, Notifications   Vaadin 8 components, migrated for parity
    └── views/                  one class per screen, the error view and the not-found view
src/main/resources
├── application.properties
├── db/h2/                      schema and sample data
└── META-INF/resources/         styles/petclinic.css and img/
```

## Tests

```bash
mvn test
```

- `OwnerRepositoryTests`: JDBC queries and saves of pets and visits
- `PetClinicApplicationTests`: boots the whole app and checks the Vaadin bootstrap page and the stylesheet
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
mvn spring-boot:run &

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

## License

The original Spring PetClinic is released under the Apache License 2.0; this fork keeps that license.

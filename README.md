# Spring PetClinic — Vaadin 8 edition

A fork of the classic [Spring PetClinic](https://github.com/spring-projects/spring-petclinic) sample.
It keeps the domain model, the database schema and the sample data, and replaces the Thymeleaf/Spring MVC
front end with a server-side **Vaadin 8** UI.

![Find owners](docs/find-owners.png)

## Stack

| Layer      | Technology                                             |
|------------|--------------------------------------------------------|
| UI         | Vaadin 8.14 (Valo theme, `@SpringUI`, `@SpringView`)   |
| Integration| Vaadin Spring Boot starter 3.2                         |
| Backend    | Spring Boot 2.7, Spring Data JPA, Hibernate Validator  |
| Database   | H2 in-memory, loaded from `db/h2/schema.sql` + `data.sql` |
| Java       | 17 or newer (tested on 21)                             |

> Vaadin 8 depends on `javax.servlet`, so the project uses Spring Boot 2.7 (the last `javax` line), not Boot 3.

## Running

```bash
mvn spring-boot:run
# or
mvn package && java -jar target/spring-petclinic-vaadin8-1.0.0-SNAPSHOT.jar
```

Then open <http://localhost:8088>. The H2 console is at <http://localhost:8088/h2-console>
(JDBC URL `jdbc:h2:mem:petclinic`).

### Production build

In development, Vaadin compiles the SCSS theme on the fly. For production, compile the theme
ahead of time and turn on Vaadin production mode:

```bash
mvn clean package -Pproduction
java -jar target/spring-petclinic-vaadin8-1.0.0-SNAPSHOT.jar --spring.profiles.active=prod
```

The `production` profile writes `styles.css` next to `styles.scss` in `src/main/resources`. The file is
gitignored, and `mvn clean` deletes it so dev mode goes back to on-the-fly compilation.

## Features

The screens match the original application:

| Screen           | Route (`#!…`)              | Notes |
|------------------|----------------------------|-------|
| Welcome          | *(empty)*                  | |
| Find owners      | `owners`                   | Search by last name prefix. Empty search lists everyone; a single match opens the owner. |
| Owner details    | `owner/{ownerId}`          | Owner info, pets and their visits |
| Add / edit owner | `owner-edit/{new\|ownerId}` | Bean Validation through `BeanValidationBinder` |
| Add / edit pet   | `pet-edit/{ownerId}/{new\|petId}` | Unique pet name per owner, birth date not in the future |
| Add visit        | `visit-new/{ownerId}/{petId}` | Shows previous visits |
| Veterinarians    | `vets`                     | Cached with Spring Cache |
| Error            | `oups`                     | Throws on purpose to show the error handler |

![Owner details](docs/owner-details.png)

## Project layout

```
src/main/java/org/springframework/samples/petclinic
├── PetClinicApplication.java
├── model/        BaseEntity, NamedEntity, Person
├── owner/        Owner, Pet, PetType, Visit, OwnerRepository
├── vet/          Vet, Specialty, VetRepository
├── system/       cache configuration
└── ui/
    ├── PetClinicUI.java        navbar + Spring navigator view display + error handler
    ├── Navigation.java         navigation shortcuts between views
    ├── ViewParams.java         parsing of "ownerId/petId" style view parameters
    └── views/                  one class per screen
src/main/resources
├── application.properties
├── db/h2/                      schema and sample data
└── VAADIN/themes/petclinic/    Valo-based SCSS theme
```

## Tests

```bash
mvn test
```

- `OwnerRepositoryTests`: JPA queries and cascading saves of pets and visits
- `PetClinicApplicationTests`: boots the whole app and checks the Vaadin bootstrap page and theme
- `ViewParamsTests`: view parameter parsing

## Parity Check

The application is being migrated to Vaadin 25 (Flow) as a *Parity Migration*: the migrated application keeps the
texts, ids and paths of this one, so that one suite of Unified UI Tests passes, unchanged, on both. The suite is in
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
mvn spring-boot:run &                       # the Vaadin 8 application, http://localhost:8088 (#! navigation)
mvn test -Pparity-vaadin8 -Dvaadin.testing.evidence-dir=target/evidence-vaadin8
```

- `-Pparity-vaadin8` runs the suite on the Vaadin 8 Testing Tool (TestBench 5.4, Chrome). TestBench 5.4 needs a
  TestBench licence key in `~/.vaadin/offlineKey` (or in the `VAADIN_OFFLINE_KEY` environment variable), and a
  ChromeDriver that matches the installed Chrome.
- `-Pparity-flow -Dparity` runs the suite on the migrated application at <http://localhost:8080>, through Selenium
  (TestBench 25). `parity-flow` is active by default and `-Pparity-vaadin8` turns it off: TestBench 5.4 and
  TestBench 25 can't share a classpath.
- The workflow `.github/workflows/parity-check.yml` does the same on GitHub Actions, with the key in the
  `VAADIN_OFFLINE_KEY` secret.

## License

The original Spring PetClinic is released under the Apache License 2.0; this fork keeps that license.

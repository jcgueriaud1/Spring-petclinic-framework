# PetClinic in Rust, with htmx

A copy of [`rust/`](../rust) in which navigating doesn't reload the page. In `rust/`, every move between views and
every successful save is a full page load: the browser parses the bundle and defines the Vaadin web components
again each time. Here [htmx](https://htmx.org) 2 fetches the next page and swaps it in, so the bundle, the components
and the theme load once, as in a single-page application. The server, its routes and its templates are the same,
and the Parity Check suite passes unchanged: 29 tests.

## What htmx changes

- `templates/layout.html`: `<body>` sets htmx's defaults for the page: `hx-target="#outlet"`,
  `hx-select="#outlet"`, `hx-swap="outerHTML show:window:top"`, `hx-push-url="true"`. A button with
  `hx-get="/owners"` fetches /owners, swaps its `#outlet` (navigation bar and view) for the current one and pushes
  the URL. The page's data (`<script type="application/json">`) moved inside `#outlet`, so it comes with the swap.
- The templates' buttons use `hx-get` where they used `data-href`.
- `frontend/src/navigation.ts`: `go(url)` does the same from code, with `htmx.ajax`: after a save, after a search
  with one match, and for the grid's links, which the grid renders and recycles itself.
- `frontend/src/app.ts`: the page's setup (`applyProps`, `bindGrids`, `bindForms`…) runs in `htmx.onLoad`, on the
  first page and on each page swapped in. The error and not-found pages come with a 500 and a 404: htmx is told to
  swap those too. Back and forward fetch the page again rather than restore a stored copy, which would lack what
  the scripts set up.
- `frontend/src/busy.ts`: htmx's requests count as busy for the UI tests' driver.

The forms still post JSON and show the field errors the server returns (`forms.ts`): that already happened without
a reload. The server still renders whole pages and the browser keeps `#outlet`; with `HX-Request` it could send
the view alone.

Measured against `rust/` in Chromium (medians of 60 runs, the same machine and session): the menu move from Vets to
Find owners takes 90 ms instead of 140, and saving a new owner shows its page in 65 ms instead of 178. Page loads,
searches and form errors take the same time. The bundle is 83 KB larger (983 KB on a first visit, against 900).
The server's work, memory and throughput don't change: it gets the same requests.

The rest of this README is `rust/`'s.

# PetClinic in Rust

The Vaadin PetClinic migrated to Rust as a *Parity Migration*, as the Vaadin 8 to Flow migration of this
repository was: the Rust application keeps the Flow application's paths, texts, ids and CSS classes, and renders the
same Vaadin web components with the same Lumo theme, so that the Parity Check suite
(`src/test/java/.../parity`) runs on it **unchanged**, through Playwright.

Every view is migrated, and the whole Parity Check suite passes on the Rust application: 29 tests of 7 classes,
the same as on the Flow application. Each view, and each form after a failed save, renders pixel for pixel as the
Flow application's.

## Stack

| Layer | Technology |
|---|---|
| HTTP | [Axum](https://github.com/tokio-rs/axum) 0.8 on Tokio, `tower-http` for the static files |
| Pages | [Askama](https://github.com/askama-rs/askama) templates, compiled with the application (`templates/`) |
| UI components | Vaadin web components 25.4, the version of the Flow application, the Lumo theme and htmx 2, bundled by Vite (`frontend/`) |
| Database | SQLite in memory through [SQLx](https://github.com/launchbadge/sqlx), loaded at startup; dates with `chrono` |

The server renders each view as a whole page; htmx swaps it into the current one. The browser defines the web
components and gives them what HTML can't, which the pages declare with `data-` attributes (`frontend/src/`):

| Attribute | Module | What it does |
|---|---|---|
| `hx-get` | htmx, `navigation.ts` | a button opens that page without reloading; `data-href` for the grid's links |
| `data-props` | `props.ts` | JSON properties for the element: a form layout's responsive steps, a combo box's items |
| `data-items` | `grids.ts` | a grid's items, from a `<script type="application/json">` element of the page |
| `data-form`, `data-field`, `data-submit` | `forms.ts` | a form, its fields, its save button |
| `data-shortcut="Enter"` | `shortcuts.ts` | Enter clicks the button, as Flow's `addClickShortcut(Key.ENTER)` |
| `data-search` | `owners.ts` | the Find Owner button's search |

Every date picker shows and reads `yyyy-MM-dd` (`dates.ts`), as the Flow application's.

### Forms

A form posts its values as JSON to its own path (`src/web/forms.rs`), and the server validates them with the Flow
application's messages: Bean Validation's for the entities' constraints (`must not be blank`, `numeric value out of
bounds (<10 digits>.<0 digits> expected)`), the Binder's for the forms' rules (`is required`, `is already in use`,
`Date is out of allowed range`), each field's in the Binder's order. The server checks a field when the user leaves it
changed, as the Binder does, and every field when the user saves. A save answers the page to open and the
notification to show there: the form keeps the notification in the session storage, and the next page shows it
(`notifications.ts`), where Flow's notification outlives a navigation in the same UI.

Find owners searches through `/api/owners`, so the page stays at `owners`, as in Flow.

### Where it differs from the Flow application

- The error view answers HTTP 500 and the not-found view 404; Flow's development mode answers 200 for both.
- A blank telephone breaks two constraints, `@NotBlank` and `@Digits`. Flow shows one of the two messages, which one
  depending on the order Hibernate Validator returns them in; this application always shows `@Digits`'s.
- `@Digits` accepts any Unicode decimal digit, as Java's `BigDecimal` reads them (`٣٤٥`); this application accepts
  ASCII digits only.
- The owner search reads `%` and `_` literally; the Spring application's `LIKE` took them for wildcards.

The application needs nothing outside `rust-htmx/`:

- `db/schema.sql` and `db/data.sql`: the Spring application's schema and sample data for SQLite, loaded at startup
- `public/`: the PetClinic stylesheet and image, served at `/styles` and `/img`

They were copied from the Spring application (`src/main/resources`), which keeps its own while it exists: a change
to one copy is not in the other.

### How the UI tests wait for the Rust application

The Parity Check's Playwright driver waits, after each action, until no Flow client is busy:
`window.Vaadin.Flow.clients[*].isActive()`. The Rust pages register such a client (`templates/layout.html`), busy
while a request is in flight: a view's script that calls the server wraps the call in `whileBusy`
(`frontend/src/busy.ts`). The client is not named `TypeScript`: with only a client of that name, the driver waits
three seconds for Flow to start.

### Errors

A handler that fails returns a `ViewError`, whose message the error view shows; a handler that panics shows the
error view too, with a generic message. The error view is rendered in a middleware (`src/web/error.rs`), in the
layout of the path that failed, so the navigation bar shows the failed view's section, as Flow does. The error view
answers 500 and the not-found view 404, where Flow's development mode answers 200 for both: the Parity Check reads
the pages, not the status.

### Grids

The driver's grid access takes only `<vaadin-grid-column>` elements for columns, not `<vaadin-grid-sort-column>`. A
sortable column is a `<vaadin-grid-column data-sorter="Caption">`, which gets a `<vaadin-grid-sorter>` in its
header, as Flow renders it. A column that shows another value than it sorts by names it with `data-text`.

## Running

Rust 1.85 or newer (edition 2024) and Node.js 20 or newer.

```bash
(cd frontend && npm install && npm run build)   # the web components, into frontend/dist
cargo run                                       # http://localhost:8080
```

`PORT` changes the port. `PETCLINIC_ASSETS` and `PETCLINIC_PUBLIC` change where the static files are read from, by
default `frontend/dist` and `public/`.

## Tests

```bash
cargo test
```

The unit tests are beside the code: among them the Spring application's `OwnerRepositoryTests` and
`ViewParamsTests`, ported. `tests/http.rs` checks the application over HTTP, as the Spring application's
`PetClinicApplicationTests`, the forms included. Neither needs the frontend build.

The Parity Check runs from the repository's root, on the Rust application running on 8080, as on the Flow one (see
the root README, *Parity Check*, for installing the Unified API):

```bash
mvn test -Pparity-flow -Dparity -Dvaadin.testing.evidence-dir=target/evidence-rust-htmx
```

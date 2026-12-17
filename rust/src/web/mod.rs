//! The user interface: one handler per view, each rendering a page of Vaadin web components inside the main layout.
//!
//! The pages keep the Flow application's paths, texts, ids and CSS classes, so that the Parity Check suite
//! (`src/test/java/.../parity`) runs on this application unchanged.

mod error;
mod forms;
mod layout;
mod owner_details;
mod owner_editor;
mod owners;
mod pet_editor;
mod vets;
mod visit_editor;
mod welcome;

use std::path::PathBuf;

use askama::Template;
use axum::Router;
use axum::http::{StatusCode, Uri};
use axum::response::{Html, IntoResponse, Response};
use axum::routing::get;
use serde::Serialize;
use tower_http::catch_panic::CatchPanicLayer;
use tower_http::services::ServeDir;
use tower_http::trace::TraceLayer;

use crate::owner::{Owner, OwnerRepository};
use crate::params;
use crate::vet::VetRepository;
pub use error::ViewError;
use layout::Layout;
pub use welcome::CRASH_MESSAGE;

/// What the handlers share.
#[derive(Clone)]
pub struct AppState {
    pub owners: OwnerRepository,
    pub vets: VetRepository,
}

/// Where the files the application serves as they are come from.
#[derive(Clone, Debug)]
pub struct StaticFiles {
    /// The Vite build of `frontend/`: the web components, the Lumo theme and the views' scripts, served at `/assets`.
    pub assets: PathBuf,
    /// The PetClinic stylesheet and images, served at the root (`/styles/petclinic.css`, `/img/pets.svg`).
    pub public: PathBuf,
}

impl Default for StaticFiles {
    /// The files in this repository: the frontend build, and the Spring application's public files, shared while
    /// both applications exist.
    fn default() -> Self {
        let root = PathBuf::from(env!("CARGO_MANIFEST_DIR"));
        Self { assets: root.join("frontend/dist"), public: root.join("../src/main/resources/META-INF/resources") }
    }
}

pub fn router(state: AppState, files: StaticFiles) -> Router {
    Router::new()
        .route("/", get(welcome::show))
        .route("/oups", get(welcome::crash))
        .route("/vets", get(vets::show))
        // the Flow routes take any parameters after the view's path ("owner/:params*"): the views read them
        .route("/owners", get(owners::show))
        .route("/owners/{*params}", get(owners::show))
        .route("/api/owners", get(owners::api_search))
        .route("/owner", get(owner_details::show))
        .route("/owner/{*params}", get(owner_details::show))
        .route("/owner-edit", get(owner_editor::show).post(owner_editor::save))
        .route("/owner-edit/{*params}", get(owner_editor::show).post(owner_editor::save))
        .route("/pet-edit", get(pet_editor::show).post(pet_editor::save))
        .route("/pet-edit/{*params}", get(pet_editor::show).post(pet_editor::save))
        .route("/visit-new", get(visit_editor::show).post(visit_editor::save))
        .route("/visit-new/{*params}", get(visit_editor::show).post(visit_editor::save))
        .nest_service("/assets", ServeDir::new(files.assets))
        // a path that is neither a view nor a file is the not-found view
        .fallback_service(ServeDir::new(files.public).not_found_service(get(not_found).with_state(())))
        .with_state(state)
        // the inner layer first: a panic fails as an error does, then the error view is rendered for either
        .layer(CatchPanicLayer::custom(error::panic_response))
        .layer(axum::middleware::from_fn(error::error_pages))
        .layer(TraceLayer::new_for_http())
}

/// The application's title, on every view.
pub const PAGE_TITLE: &str = "PetClinic :: a Spring Framework demonstration";

/// A rendered view, or the error view.
pub type ViewResult = Result<Response, ViewError>;

fn render(template: &impl Template, status: StatusCode) -> ViewResult {
    Ok((status, Html(template.render()?)).into_response())
}

/// The owner the first parameter names, or the error the Flow application's views fail with.
async fn find_owner(state: &AppState, parameters: &str) -> Result<Owner, ViewError> {
    let owner = match params::int_at(parameters, 0) {
        Some(id) => state.owners.find_by_id(id).await?,
        None => None,
    };
    owner.ok_or_else(|| ViewError::from(anyhow::anyhow!("Owner not found: {parameters}")))
}

/// The owner the first parameter names and the id of the owner's pet the second one names, or the error the Flow
/// application's views fail with.
async fn find_pet(state: &AppState, parameters: &str) -> Result<(Owner, i64), ViewError> {
    let owner = find_owner(state, parameters).await?;
    let pet = params::int_at(parameters, 1).and_then(|id| owner.pet(id)).map(|pet| pet.id);
    match pet {
        Some(pet) => Ok((owner, pet)),
        None => Err(anyhow::anyhow!("Pet not found: {parameters}").into()),
    }
}

/// The not-found view: the path the user asked for, and a link back to Find owners.
#[derive(Template)]
#[template(path = "not_found.html")]
struct NotFoundView {
    layout: Layout,
    path: String,
}

async fn not_found(uri: Uri) -> Response {
    let path = uri.path().trim_start_matches('/').to_owned();
    let view = NotFoundView { layout: Layout::for_path(&path), path };
    render(&view, StatusCode::NOT_FOUND).unwrap_or_else(IntoResponse::into_response)
}

/// JSON for a `<script type="application/json">` element, from which a view's script reads a grid's items: `<` is
/// escaped, so that no text in the data can end the element.
fn script_json(value: &impl Serialize) -> Result<String, serde_json::Error> {
    Ok(serde_json::to_string(value)?.replace('<', "\\u003c"))
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn script_json_cannot_end_the_script_element() {
        let json = script_json(&["</script><b>"]).unwrap();
        assert_eq!(json, r#"["\u003c/script>\u003cb>"]"#);
        assert_eq!(serde_json::from_str::<Vec<String>>(&json).unwrap(), ["</script><b>"]);
    }
}

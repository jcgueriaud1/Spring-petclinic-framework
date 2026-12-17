//! The user interface: one handler per view, each rendering a page of Vaadin web components inside the main layout.
//!
//! The pages keep the Flow application's paths, texts, ids and CSS classes, so that the Parity Check suite
//! (`src/test/java/.../parity`) runs on this application unchanged.

mod layout;
mod vets;

use std::path::PathBuf;

use askama::Template;
use axum::Router;
use axum::http::{StatusCode, Uri};
use axum::response::{Html, IntoResponse, Response};
use axum::routing::get;
use serde::Serialize;
use tower_http::services::ServeDir;
use tower_http::trace::TraceLayer;

use crate::vet::VetRepository;
use layout::Layout;

/// What the handlers share.
#[derive(Clone)]
pub struct AppState {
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
        .route("/vets", get(vets::show))
        .nest_service("/assets", ServeDir::new(files.assets))
        // a path that is neither a view nor a file is the not-found view
        .fallback_service(ServeDir::new(files.public).not_found_service(get(not_found).with_state(())))
        .with_state(state)
        .layer(TraceLayer::new_for_http())
}

/// The application's title, on every view.
pub const PAGE_TITLE: &str = "PetClinic :: a Spring Framework demonstration";

/// A rendered view, or the error view.
pub type ViewResult = Result<Response, ViewError>;

fn render(template: &impl Template, status: StatusCode) -> ViewResult {
    Ok((status, Html(template.render()?)).into_response())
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

/// The error view: shown when a view fails, with the error's message, as the Flow application's `ErrorView`.
#[derive(Template)]
#[template(path = "error.html")]
struct ErrorView {
    layout: Layout,
    message: String,
}

/// An error that ends a request with the error view.
#[derive(Debug)]
pub struct ViewError(anyhow::Error);

impl<E: Into<anyhow::Error>> From<E> for ViewError {
    fn from(error: E) -> Self {
        Self(error.into())
    }
}

impl IntoResponse for ViewError {
    fn into_response(self) -> Response {
        tracing::error!(error = ?self.0, "a view failed");
        let view = ErrorView { layout: Layout::for_path("oups"), message: self.0.to_string() };
        match view.render() {
            Ok(html) => (StatusCode::INTERNAL_SERVER_ERROR, Html(html)).into_response(),
            Err(_) => (StatusCode::INTERNAL_SERVER_ERROR, "An unexpected error occurred.").into_response(),
        }
    }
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

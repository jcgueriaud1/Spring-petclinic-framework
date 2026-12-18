//! Veterinarians: `vets`, a grid of names and specialties (the Flow application's `VetsView`).

use askama::Template;
use axum::extract::State;
use axum::http::StatusCode;
use serde::Serialize;

use super::layout::Layout;
use super::{AppState, ViewResult, render, script_json};
use crate::vet::Vet;

#[derive(Template)]
#[template(path = "vets.html")]
struct VetsView {
    layout: Layout,
    /// The grid's items, as JSON.
    items: String,
}

/// A row of the grid.
#[derive(Serialize)]
#[serde(rename_all = "camelCase")]
struct VetRow {
    name: String,
    /// What the Name column sorts by: the last name, ignoring case, as the Flow grid's comparator.
    name_sort: String,
    specialties: String,
}

impl From<&Vet> for VetRow {
    fn from(vet: &Vet) -> Self {
        Self { name: vet.full_name(), name_sort: vet.last_name.to_lowercase(), specialties: vet.specialties_as_text() }
    }
}

pub async fn show(State(state): State<AppState>) -> ViewResult {
    let vets = state.vets.find_all().await?;
    let rows: Vec<VetRow> = vets.iter().map(VetRow::from).collect();
    render(&VetsView { layout: Layout::for_path("vets"), items: script_json(&rows)? }, StatusCode::OK)
}

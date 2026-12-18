//! Find owners: `owners`, a last name field, a Find Owner button and the owners grid (the Flow application's
//! `FindOwnersView`). `owners/Davis` opens it with that last name searched.
//!
//! The Find Owner button asks `/api/owners` and updates the page, which stays at `owners`, as in Flow; a search that
//! matches one owner opens that owner (`frontend/src/owners.ts`).

use askama::Template;
use axum::Json;
use axum::extract::{Path, Query, State};
use axum::http::StatusCode;
use serde::{Deserialize, Serialize};

use super::layout::Layout;
use super::{AppState, ViewResult, render, script_json};
use crate::owner::Owner;

/// The field's error when no owner matches.
const NOT_FOUND: &str = "has not been found";

#[derive(Template)]
#[template(path = "find_owners.html")]
struct FindOwnersView {
    layout: Layout,
    last_name: String,
    error: Option<&'static str>,
    items: String,
}

/// A row of the owners grid.
#[derive(Serialize)]
#[serde(rename_all = "camelCase")]
pub struct OwnerRow {
    name: String,
    /// What the Name column sorts by: the full name, ignoring case, as the Flow grid's comparator.
    name_sort: String,
    href: String,
    address: String,
    city: String,
    telephone: String,
    pets: String,
}

impl From<&Owner> for OwnerRow {
    fn from(owner: &Owner) -> Self {
        Self {
            name: owner.full_name(),
            name_sort: owner.full_name().to_lowercase(),
            href: format!("/owner/{}", owner.id),
            address: owner.address.clone(),
            city: owner.city.clone(),
            telephone: owner.telephone.clone(),
            pets: owner.pets.iter().map(|pet| pet.name.as_str()).collect::<Vec<_>>().join(", "),
        }
    }
}

/// The owners whose last name starts with `last_name`, trimmed, and the field's error when there are none.
async fn search(state: &AppState, last_name: &str) -> anyhow::Result<(Vec<OwnerRow>, Option<&'static str>)> {
    let owners = state.owners.find_by_last_name(last_name.trim()).await?;
    let error = owners.is_empty().then_some(NOT_FOUND);
    Ok((owners.iter().map(OwnerRow::from).collect(), error))
}

/// The view, listing the owners the last name in its path matches: everybody without one. Opening it never jumps to
/// a single match, as in Flow.
pub async fn show(State(state): State<AppState>, params: Option<Path<String>>) -> ViewResult {
    let last_name = params.map(|Path(p)| p).unwrap_or_default();
    let (rows, error) = search(&state, &last_name).await?;
    let view = FindOwnersView { layout: Layout::for_path("owners"), last_name, error, items: script_json(&rows)? };
    render(&view, StatusCode::OK)
}

#[derive(Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct SearchQuery {
    #[serde(default)]
    last_name: String,
}

#[derive(Serialize)]
pub struct SearchResult {
    owners: Vec<OwnerRow>,
    error: Option<&'static str>,
}

/// The Find Owner button's search.
pub async fn api_search(
    State(state): State<AppState>,
    Query(query): Query<SearchQuery>,
) -> Result<Json<SearchResult>, super::ViewError> {
    let (owners, error) = search(&state, &query.last_name).await?;
    Ok(Json(SearchResult { owners, error }))
}

//! Owner details: `owner/{ownerId}`, the owner, the owner's pets and their visits (the Flow application's
//! `OwnerDetailsView`).

use askama::Template;
use axum::extract::{Path, State};
use axum::http::StatusCode;
use serde::Serialize;

use super::layout::Layout;
use super::{AppState, ViewResult, find_owner, render, script_json};
use crate::owner::{Owner, Pet, Visit};

#[derive(Template)]
#[template(path = "owner_details.html")]
struct OwnerDetailsView {
    layout: Layout,
    owner: Owner,
    pets: Vec<PetCard>,
}

struct PetCard {
    id: i64,
    name: String,
    birth_date: String,
    pet_type: String,
    owner_id: i64,
    /// The visits grid's items, as JSON; none when the pet has had no visits.
    visits: Option<String>,
}

/// A row of a visits grid.
#[derive(Serialize)]
pub struct VisitRow {
    date: String,
    description: String,
}

impl From<&Visit> for VisitRow {
    fn from(visit: &Visit) -> Self {
        Self { date: date_text(visit.date), description: visit.description.clone() }
    }
}

/// A date as the views show it, `yyyy-MM-dd`; empty for none.
pub fn date_text(date: Option<chrono::NaiveDate>) -> String {
    date.map(|d| d.to_string()).unwrap_or_default()
}

impl PetCard {
    fn new(owner: &Owner, pet: &Pet) -> Result<Self, serde_json::Error> {
        let visits = if pet.visits.is_empty() {
            None
        } else {
            Some(script_json(&pet.visits.iter().map(VisitRow::from).collect::<Vec<_>>())?)
        };
        Ok(Self {
            id: pet.id,
            name: pet.name.clone(),
            birth_date: date_text(pet.birth_date),
            pet_type: pet.pet_type.name.clone(),
            owner_id: owner.id,
            visits,
        })
    }
}

pub async fn show(State(state): State<AppState>, params: Option<Path<String>>) -> ViewResult {
    let params = params.map(|Path(p)| p).unwrap_or_default();
    let owner = find_owner(&state, &params).await?;
    let pets = owner.pets.iter().map(|pet| PetCard::new(&owner, pet)).collect::<Result<_, _>>()?;
    render(&OwnerDetailsView { layout: Layout::for_path("owner"), owner, pets }, StatusCode::OK)
}

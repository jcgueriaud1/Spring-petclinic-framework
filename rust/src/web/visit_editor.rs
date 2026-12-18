//! The visit's form: `visit-new/{ownerId}/{petId}` books a visit for the pet, and shows its previous visits (the
//! Flow application's `VisitEditorView`).

use askama::Template;
use axum::Json;
use axum::extract::{Path, State};
use axum::http::StatusCode;
use axum::response::{IntoResponse, Response};
use serde::{Deserialize, Serialize};

use super::forms::{self, Saved, Submission};
use super::layout::Layout;
use super::owner_details::{VisitRow, date_text};
use super::{AppState, ViewError, ViewResult, find_pet, render, script_json};
use crate::validation::{FieldErrors, NOT_BLANK, REQUIRED, is_blank};

#[derive(Template)]
#[template(path = "visit_editor.html")]
struct VisitEditorView {
    layout: Layout,
    owner_id: i64,
    /// The date the form starts with: today, as a new `Visit` of the Spring application.
    date: String,
    pet: String,
    visits: String,
}

/// The pet grid's one row.
#[derive(Serialize)]
#[serde(rename_all = "camelCase")]
struct PetRow {
    name: String,
    birth_date: String,
    #[serde(rename = "type")]
    pet_type: String,
    owner: String,
}

pub async fn show(State(state): State<AppState>, params: Option<Path<String>>) -> ViewResult {
    let params = params.map(|Path(p)| p).unwrap_or_default();
    let (owner, pet_id) = find_pet(&state, &params).await?;
    let pet = owner.pet(pet_id).expect("find_pet found it");
    let row = PetRow {
        name: pet.name.clone(),
        birth_date: date_text(pet.birth_date),
        pet_type: pet.pet_type.name.clone(),
        owner: owner.full_name(),
    };
    let view = VisitEditorView {
        layout: Layout::for_path("visit-new"),
        owner_id: owner.id,
        date: chrono::Local::now().date_naive().to_string(),
        pet: script_json(&[row])?,
        visits: script_json(&pet.visits.iter().map(VisitRow::from).collect::<Vec<_>>())?,
    };
    render(&view, StatusCode::OK)
}

#[derive(Deserialize)]
pub struct VisitForm {
    #[serde(default)]
    date: String,
    #[serde(default)]
    description: String,
}

fn validate(form: &VisitForm) -> FieldErrors {
    let mut errors = FieldErrors::new();
    if forms::date(&form.date).is_none() {
        errors.insert("date", REQUIRED.to_owned());
    }
    if form.description.is_empty() {
        errors.insert("description", REQUIRED.to_owned());
    } else if is_blank(&form.description) {
        errors.insert("description", NOT_BLANK.to_owned());
    }
    errors
}

pub async fn save(
    State(state): State<AppState>,
    params: Option<Path<String>>,
    Json(submission): Json<Submission<VisitForm>>,
) -> Result<Response, ViewError> {
    let params = params.map(|Path(p)| p).unwrap_or_default();
    let (owner, pet_id) = find_pet(&state, &params).await?;
    if let Some(answer) = submission.answer_without_saving(validate(&submission.values)) {
        return Ok(answer);
    }
    let form = submission.values;
    state.owners.insert_visit(pet_id, forms::date(&form.date).expect("validated"), &form.description).await?;
    Ok(Saved { location: format!("/owner/{}", owner.id), notification: "Your visit has been booked" }.into_response())
}

#[cfg(test)]
mod tests {
    use super::*;

    fn errors(date: &str, description: &str) -> FieldErrors {
        validate(&VisitForm { date: date.into(), description: description.into() })
    }

    #[test]
    fn needs_a_date_and_a_description() {
        assert!(errors("2026-11-30", "wing check").is_empty());
        assert_eq!(errors("", "")["date"], REQUIRED);
        assert_eq!(errors("2026-11-30", "")["description"], REQUIRED);
        assert_eq!(errors("2026-11-30", "  ")["description"], NOT_BLANK);
    }
}

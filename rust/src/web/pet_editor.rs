//! The pet's form: `pet-edit/{ownerId}/new` adds a pet to the owner, `pet-edit/{ownerId}/{petId}` edits one (the
//! Flow application's `PetEditorView`).

use askama::Template;
use axum::Json;
use axum::extract::{Path, State};
use axum::http::StatusCode;
use axum::response::{IntoResponse, Response};
use chrono::NaiveDate;
use serde::{Deserialize, Serialize};

use super::forms::{self, Saved, Submission};
use super::layout::Layout;
use super::{AppState, ViewError, ViewResult, find_owner, find_pet, render};
use crate::owner::{Owner, PetType, PetValues};
use crate::params;
use crate::validation::{FieldErrors, NOT_BLANK, REQUIRED, is_blank};

/// The date picker's message for a date after its maximum, the Flow application's (Vaadin 8's).
pub const DATE_OUT_OF_RANGE: &str = "Date is out of allowed range";

#[derive(Template)]
#[template(path = "pet_editor.html")]
struct PetEditorView {
    layout: Layout,
    owner_name: String,
    owner_id: i64,
    title: &'static str,
    save: &'static str,
    name: String,
    birth_date: String,
    /// The latest birth date: today.
    max_date: String,
    /// The Type combo box's properties, as JSON: its items and its value.
    type_props: String,
}

#[derive(Serialize)]
struct TypeProps {
    items: Vec<TypeItem>,
    value: String,
}

#[derive(Serialize)]
struct TypeItem {
    label: String,
    value: String,
}

/// The owner the path names, and its pet, `None` for a new one.
async fn owner_and_pet(state: &AppState, params: &str) -> Result<(Owner, Option<i64>), ViewError> {
    if params::is_new_at(params, 1) {
        Ok((find_owner(state, params).await?, None))
    } else {
        let (owner, pet) = find_pet(state, params).await?;
        Ok((owner, Some(pet)))
    }
}

fn today() -> NaiveDate {
    chrono::Local::now().date_naive()
}

pub async fn show(State(state): State<AppState>, params: Option<Path<String>>) -> ViewResult {
    let params = params.map(|Path(p)| p).unwrap_or_default();
    let (owner, pet_id) = owner_and_pet(&state, &params).await?;
    let pet = pet_id.and_then(|id| owner.pet(id));
    let types = state.owners.find_pet_types().await?;
    let type_props = TypeProps {
        items: types.iter().map(|t| TypeItem { label: t.name.clone(), value: t.id.to_string() }).collect(),
        value: pet.map(|p| p.pet_type.id.to_string()).unwrap_or_default(),
    };
    let view = PetEditorView {
        layout: Layout::for_path("pet-edit"),
        owner_name: owner.full_name(),
        owner_id: owner.id,
        title: if pet.is_some() { "Edit Pet" } else { "New Pet" },
        save: if pet.is_some() { "Update Pet" } else { "Add Pet" },
        name: pet.map(|p| p.name.clone()).unwrap_or_default(),
        birth_date: pet.and_then(|p| p.birth_date).map(|d| d.to_string()).unwrap_or_default(),
        max_date: today().to_string(),
        type_props: serde_json::to_string(&type_props)?,
    };
    render(&view, StatusCode::OK)
}

#[derive(Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct PetForm {
    #[serde(default)]
    name: String,
    #[serde(default)]
    birth_date: String,
    #[serde(default, rename = "type")]
    type_id: String,
}

/// The Flow Binder's rules, in its order for each field: required, then the form's own rules, then the `Pet`'s
/// constraints.
fn validate(form: &PetForm, owner: &Owner, pet_id: Option<i64>, types: &[PetType], today: NaiveDate) -> FieldErrors {
    let mut errors = FieldErrors::new();
    if form.name.is_empty() {
        errors.insert("name", REQUIRED.to_owned());
    } else if owner.other_pet_named(form.name.trim(), pet_id).is_some() {
        errors.insert("name", "is already in use".to_owned());
    } else if is_blank(&form.name) {
        errors.insert("name", NOT_BLANK.to_owned());
    }
    match forms::date(&form.birth_date) {
        None => {
            errors.insert("birthDate", REQUIRED.to_owned());
        }
        Some(date) if date > today => {
            errors.insert("birthDate", DATE_OUT_OF_RANGE.to_owned());
        }
        Some(_) => {}
    }
    if !types.iter().any(|t| t.id.to_string() == form.type_id) {
        errors.insert("type", REQUIRED.to_owned());
    }
    errors
}

pub async fn save(
    State(state): State<AppState>,
    params: Option<Path<String>>,
    Json(submission): Json<Submission<PetForm>>,
) -> Result<Response, ViewError> {
    let params = params.map(|Path(p)| p).unwrap_or_default();
    let (owner, pet_id) = owner_and_pet(&state, &params).await?;
    let types = state.owners.find_pet_types().await?;
    let errors = validate(&submission.values, &owner, pet_id, &types, today());
    if let Some(answer) = submission.answer_without_saving(errors) {
        return Ok(answer);
    }
    let form = submission.values;
    let values = PetValues {
        name: form.name,
        birth_date: forms::date(&form.birth_date).expect("validated"),
        type_id: form.type_id.parse().expect("validated"),
    };
    let notification = match pet_id {
        None => {
            state.owners.insert_pet(owner.id, &values).await?;
            "New Pet has been Added"
        }
        Some(pet_id) => {
            state.owners.update_pet(owner.id, pet_id, &values).await?;
            "Pet details has been edited"
        }
    };
    Ok(Saved { location: format!("/owner/{}", owner.id), notification }.into_response())
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::owner::Pet;

    fn day(y: i32, m: u32, d: u32) -> NaiveDate {
        NaiveDate::from_ymd_opt(y, m, d).unwrap()
    }

    fn owner() -> Owner {
        let pet = |id, name: &str| Pet {
            id,
            name: name.into(),
            birth_date: None,
            pet_type: PetType { id: 1, name: "cat".into() },
            visits: Vec::new(),
        };
        Owner {
            id: 6,
            first_name: "Jean".into(),
            last_name: "Coleman".into(),
            address: String::new(),
            city: String::new(),
            telephone: String::new(),
            pets: vec![pet(8, "Max"), pet(7, "Samantha")],
        }
    }

    fn types() -> Vec<PetType> {
        vec![PetType { id: 1, name: "cat".into() }, PetType { id: 2, name: "dog".into() }]
    }

    fn errors(name: &str, birth_date: &str, type_id: &str, pet_id: Option<i64>) -> FieldErrors {
        let form = PetForm { name: name.into(), birth_date: birth_date.into(), type_id: type_id.into() };
        validate(&form, &owner(), pet_id, &types(), day(2026, 12, 17))
    }

    #[test]
    fn accepts_a_complete_pet() {
        assert!(errors("Bitsy", "2021-05-17", "2", None).is_empty());
        assert!(errors("Max", "2026-12-17", "1", Some(8)).is_empty(), "today, and its own name");
    }

    #[test]
    fn requires_every_field() {
        let errors = errors("", "", "", None);
        assert_eq!(errors.values().collect::<Vec<_>>(), [REQUIRED; 3]);
    }

    #[test]
    fn rejects_another_pets_name_ignoring_case_and_spaces() {
        assert_eq!(errors(" samantha ", "2021-05-17", "1", Some(8))["name"], "is already in use");
        assert_eq!(errors("Max", "2021-05-17", "1", None)["name"], "is already in use");
    }

    #[test]
    fn a_blank_name_must_not_be_blank() {
        assert_eq!(errors("   ", "2021-05-17", "1", None)["name"], NOT_BLANK);
    }

    #[test]
    fn rejects_a_birth_date_in_the_future_or_unknown_type() {
        let errors = errors("Future", "2026-12-18", "99", None);
        assert_eq!(errors["birthDate"], DATE_OUT_OF_RANGE);
        assert_eq!(errors["type"], REQUIRED);
    }
}

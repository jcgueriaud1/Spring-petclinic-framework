//! The owner's form: `owner-edit/new` adds an owner, `owner-edit/{ownerId}` edits one (the Flow application's
//! `OwnerEditorView`). Its fields have the constraints of the Spring application's `Owner`.

use askama::Template;
use axum::Json;
use axum::extract::{Path, State};
use axum::http::StatusCode;
use axum::response::{IntoResponse, Response};
use serde::Deserialize;

use super::forms::{Saved, Submission};
use super::layout::Layout;
use super::{AppState, ViewError, ViewResult, find_owner, render};
use crate::owner::OwnerValues;
use crate::params;
use crate::validation::{FieldErrors, NOT_BLANK, digits_message, has_digits, is_blank};

#[derive(Template)]
#[template(path = "owner_editor.html")]
struct OwnerEditorView {
    layout: Layout,
    values: OwnerValues,
    /// Where Cancel goes: the owner, or Find owners for a new owner.
    cancel: String,
    save: &'static str,
}

/// The owner the path names, `None` for a new one.
async fn owner_id(state: &AppState, params: &str) -> Result<Option<i64>, ViewError> {
    if params::is_new_at(params, 0) { Ok(None) } else { Ok(Some(find_owner(state, params).await?.id)) }
}

pub async fn show(State(state): State<AppState>, params: Option<Path<String>>) -> ViewResult {
    let params = params.map(|Path(p)| p).unwrap_or_default();
    let view = if params::is_new_at(&params, 0) {
        OwnerEditorView {
            layout: Layout::for_path("owner-edit"),
            values: OwnerValues::default(),
            cancel: "/owners".into(),
            save: "Add Owner",
        }
    } else {
        let owner = find_owner(&state, &params).await?;
        OwnerEditorView {
            layout: Layout::for_path("owner-edit"),
            cancel: format!("/owner/{}", owner.id),
            values: OwnerValues {
                first_name: owner.first_name,
                last_name: owner.last_name,
                address: owner.address,
                city: owner.city,
                telephone: owner.telephone,
            },
            save: "Update Owner",
        }
    };
    render(&view, StatusCode::OK)
}

#[derive(Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct OwnerForm {
    #[serde(default)]
    first_name: String,
    #[serde(default)]
    last_name: String,
    #[serde(default)]
    address: String,
    #[serde(default)]
    city: String,
    #[serde(default)]
    telephone: String,
}

/// `@NotBlank` on every field, `@Digits(integer = 10, fraction = 0)` on the telephone. A blank telephone breaks both:
/// the Flow application shows the `@Digits` message, so this does.
fn validate(form: &OwnerForm) -> FieldErrors {
    let mut errors = FieldErrors::new();
    for (name, value) in [
        ("firstName", &form.first_name),
        ("lastName", &form.last_name),
        ("address", &form.address),
        ("city", &form.city),
    ] {
        if is_blank(value) {
            errors.insert(name, NOT_BLANK.to_owned());
        }
    }
    if !has_digits(&form.telephone, 10, 0) {
        errors.insert("telephone", digits_message(10, 0));
    } else if is_blank(&form.telephone) {
        errors.insert("telephone", NOT_BLANK.to_owned());
    }
    errors
}

pub async fn save(
    State(state): State<AppState>,
    params: Option<Path<String>>,
    Json(submission): Json<Submission<OwnerForm>>,
) -> Result<Response, ViewError> {
    let params = params.map(|Path(p)| p).unwrap_or_default();
    let id = owner_id(&state, &params).await?;
    if let Some(answer) = submission.answer_without_saving(validate(&submission.values)) {
        return Ok(answer);
    }
    let form = submission.values;
    let values = OwnerValues {
        first_name: form.first_name,
        last_name: form.last_name,
        address: form.address,
        city: form.city,
        telephone: form.telephone,
    };
    let saved = match id {
        None => Saved {
            location: format!("/owner/{}", state.owners.insert_owner(&values).await?),
            notification: "New Owner Created",
        },
        Some(id) => {
            state.owners.update_owner(id, &values).await?;
            Saved { location: format!("/owner/{id}"), notification: "Owner Values Updated" }
        }
    };
    Ok(saved.into_response())
}

#[cfg(test)]
mod tests {
    use super::*;

    fn form(telephone: &str) -> OwnerForm {
        OwnerForm {
            first_name: "Ada".into(),
            last_name: "Lovelace".into(),
            address: "1 Parity Street".into(),
            city: "Espoo".into(),
            telephone: telephone.into(),
        }
    }

    #[test]
    fn accepts_a_complete_owner() {
        assert!(validate(&form("0401112222")).is_empty());
    }

    #[test]
    fn says_what_is_wrong_as_the_flow_application() {
        let errors = validate(&OwnerForm { first_name: " ".into(), city: String::new(), ..form("call me") });
        assert_eq!(errors.get("firstName").map(String::as_str), Some(NOT_BLANK));
        assert_eq!(errors.get("city").map(String::as_str), Some(NOT_BLANK));
        assert_eq!(
            errors.get("telephone").map(String::as_str),
            Some("numeric value out of bounds (<10 digits>.<0 digits> expected)")
        );
        assert_eq!(errors.len(), 3);
    }

    #[test]
    fn a_blank_telephone_breaks_the_digits_rule() {
        assert_eq!(validate(&form("")).get("telephone"), Some(&digits_message(10, 0)));
    }
}

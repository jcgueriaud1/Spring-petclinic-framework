//! What the forms send and get back. A form posts its values as JSON to its own path, `frontend/src/forms.ts`:
//!
//! - when the user leaves a field they changed, with `validate` naming that field: the answer is that field's
//!   error, if any, as the Flow application's Binder validates a field when its value changes;
//! - when the user saves: the answer is every field's error, with 422, and nothing is saved; or the path of the page
//!   to open and the notification to show there.

use axum::Json;
use axum::http::StatusCode;
use axum::response::{IntoResponse, Response};
use serde::{Deserialize, Serialize};

use crate::validation::FieldErrors;

#[derive(Deserialize)]
pub struct Submission<V> {
    pub values: V,
    /// The field to validate, alone; nothing is saved.
    #[serde(default)]
    pub validate: Option<String>,
}

/// Where to go after a save, and what to tell the user there.
#[derive(Serialize)]
pub struct Saved {
    pub location: String,
    pub notification: &'static str,
}

#[derive(Serialize)]
struct Errors {
    errors: FieldErrors,
}

impl<V> Submission<V> {
    /// The answer when the values are not to be saved: to a field's validation, that field's error; to a save that
    /// `errors` stops, the errors. `None` when the values are to be saved.
    pub fn answer_without_saving(&self, mut errors: FieldErrors) -> Option<Response> {
        if let Some(field) = &self.validate {
            errors.retain(|name, _| name == field);
            return Some(Json(Errors { errors }).into_response());
        }
        if errors.is_empty() {
            None
        } else {
            Some((StatusCode::UNPROCESSABLE_ENTITY, Json(Errors { errors })).into_response())
        }
    }
}

impl IntoResponse for Saved {
    fn into_response(self) -> Response {
        Json(self).into_response()
    }
}

/// A date from a form: `yyyy-MM-dd`, or none when empty or not a date (the date picker sends what it parsed).
pub fn date(value: &str) -> Option<chrono::NaiveDate> {
    chrono::NaiveDate::parse_from_str(value, "%Y-%m-%d").ok()
}

#[cfg(test)]
mod tests {
    use super::*;

    fn submission(validate: Option<&str>) -> Submission<()> {
        Submission { values: (), validate: validate.map(str::to_owned) }
    }

    fn errors() -> FieldErrors {
        FieldErrors::from([("city", "must not be blank".to_owned()), ("telephone", "bad".to_owned())])
    }

    #[test]
    fn validating_a_field_answers_its_error_only() {
        let response = submission(Some("city")).answer_without_saving(errors()).unwrap();
        assert_eq!(response.status(), StatusCode::OK);
    }

    #[test]
    fn saving_stops_on_errors() {
        let response = submission(None).answer_without_saving(errors()).unwrap();
        assert_eq!(response.status(), StatusCode::UNPROCESSABLE_ENTITY);
        assert!(submission(None).answer_without_saving(FieldErrors::new()).is_none());
    }

    #[test]
    fn reads_iso_dates_only() {
        assert_eq!(date("2021-05-17"), chrono::NaiveDate::from_ymd_opt(2021, 5, 17));
        assert_eq!(date(""), None);
        assert_eq!(date("5/17/2021"), None);
    }
}

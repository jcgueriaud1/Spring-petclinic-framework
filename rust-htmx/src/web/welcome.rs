//! The welcome view (the empty path) and the view that fails on purpose, `oups` (the Flow application's
//! `WelcomeView` and `CrashView`).

use askama::Template;
use axum::http::StatusCode;

use super::layout::Layout;
use super::{ViewError, ViewResult, render};

#[derive(Template)]
#[template(path = "welcome.html")]
struct WelcomeView {
    layout: Layout,
}

pub async fn show() -> ViewResult {
    render(&WelcomeView { layout: Layout::for_path("") }, StatusCode::OK)
}

/// The message of the error `oups` fails with, the Flow application's.
pub const CRASH_MESSAGE: &str = "Expected: view used to showcase what happens when an exception is thrown";

/// Fails, to show the error view.
pub async fn crash() -> ViewResult {
    Err(ViewError::from(anyhow::anyhow!(CRASH_MESSAGE)))
}

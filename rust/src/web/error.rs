//! The error view, shown when a view fails, with the error's message (the Flow application's `ErrorView`).
//!
//! A handler fails by returning a [`ViewError`], or by panicking. Either way the response carries what went wrong,
//! and [`error_pages`], which knows the path the user asked for, renders the error view in the layout of that path:
//! the navigation bar shows the section of the view that failed, as in the Flow application.

use std::any::Any;

use askama::Template;
use axum::body::Body;
use axum::extract::Request;
use axum::http::StatusCode;
use axum::middleware::Next;
use axum::response::{Html, IntoResponse, Response};

use super::layout::Layout;

/// The message when the error has none to show: a panic's, which may say more about the code than the user needs.
const UNEXPECTED: &str = "An unexpected error occurred.";

#[derive(Template)]
#[template(path = "error.html")]
struct ErrorView {
    layout: Layout,
    message: String,
}

/// An error that ends a request with the error view, showing the error's message.
#[derive(Debug)]
pub struct ViewError(anyhow::Error);

impl<E: Into<anyhow::Error>> From<E> for ViewError {
    fn from(error: E) -> Self {
        Self(error.into())
    }
}

/// What a failed response carries to [`error_pages`].
#[derive(Clone)]
struct Failure {
    message: String,
}

impl IntoResponse for ViewError {
    fn into_response(self) -> Response {
        tracing::error!(error = ?self.0, "a view failed");
        failure(self.0.to_string())
    }
}

fn failure(message: String) -> Response {
    let mut response = StatusCode::INTERNAL_SERVER_ERROR.into_response();
    response.extensions_mut().insert(Failure { message });
    response
}

/// For `tower_http`'s `CatchPanicLayer`: a panicking handler fails as one returning an error does.
pub fn panic_response(panic: Box<dyn Any + Send + 'static>) -> Response<Body> {
    let detail = panic
        .downcast_ref::<String>()
        .map(String::as_str)
        .or_else(|| panic.downcast_ref::<&str>().copied())
        .unwrap_or("(no message)");
    tracing::error!(panic = detail, "a view panicked");
    failure(UNEXPECTED.to_owned())
}

/// Middleware: renders the error view for a response that failed, in the layout of the path the user asked for.
pub async fn error_pages(request: Request, next: Next) -> Response {
    let path = request.uri().path().trim_start_matches('/').to_owned();
    let response = next.run(request).await;
    let Some(failure) = response.extensions().get::<Failure>().cloned() else {
        return response;
    };
    let view = ErrorView { layout: Layout::for_path(&path), message: failure.message };
    match view.render() {
        Ok(html) => (StatusCode::INTERNAL_SERVER_ERROR, Html(html)).into_response(),
        Err(_) => (StatusCode::INTERNAL_SERVER_ERROR, UNEXPECTED).into_response(),
    }
}

#[cfg(test)]
mod tests {
    use axum::Router;
    use axum::body::Body;
    use axum::http::Request;
    use axum::routing::get;
    use http_body_util::BodyExt;
    use tower::ServiceExt;
    use tower_http::catch_panic::CatchPanicLayer;

    use super::*;

    async fn get_page(path: &str) -> (StatusCode, String) {
        let app = Router::new()
            .route("/owner/1", get(|| async { Err::<(), _>(ViewError::from(anyhow::anyhow!("No owner <1>"))) }))
            .route("/panics", get(panics))
            .layer(CatchPanicLayer::custom(panic_response))
            .layer(axum::middleware::from_fn(error_pages));
        let response = app.oneshot(Request::get(path).body(Body::empty()).unwrap()).await.unwrap();
        let status = response.status();
        let body = response.into_body().collect().await.unwrap().to_bytes();
        (status, String::from_utf8(body.to_vec()).unwrap())
    }

    async fn panics() -> &'static str {
        panic!("index out of bounds")
    }

    #[tokio::test]
    async fn shows_the_message_in_the_layout_of_the_failed_view() {
        let (status, body) = get_page("/owner/1").await;

        assert_eq!(status, StatusCode::INTERNAL_SERVER_ERROR);
        assert!(
            body.contains(r#"<span class="v-label pc-error-message" id="error-message">No owner &#60;1&#62;</span>"#)
        );
        assert!(body.contains(r#"class="pc-nav-item active" theme="tertiary" id="nav-owners""#));
    }

    #[tokio::test]
    async fn shows_a_panic_without_its_message() {
        let (status, body) = get_page("/panics").await;

        assert_eq!(status, StatusCode::INTERNAL_SERVER_ERROR);
        assert!(body.contains(&format!(r#"id="error-message">{UNEXPECTED}</span>"#)));
        assert!(!body.contains("index out of bounds"));
    }
}

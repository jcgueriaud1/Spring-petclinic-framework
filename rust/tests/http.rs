//! The application over HTTP, without a browser: the Rust counterpart of the Spring application's
//! `PetClinicApplicationTests`. What the pages do in a browser is the Parity Check's (src/test/java/.../parity).

use axum::Router;
use axum::body::Body;
use axum::http::{Request, StatusCode, header};
use http_body_util::BodyExt;
use petclinic::web::StaticFiles;
use tower::ServiceExt;

async fn app() -> Router {
    petclinic::app(StaticFiles::default()).await.unwrap()
}

async fn get(path: &str) -> (StatusCode, String, String) {
    let response = app().await.oneshot(Request::get(path).body(Body::empty()).unwrap()).await.unwrap();
    let status = response.status();
    let content_type =
        response.headers().get(header::CONTENT_TYPE).map(|v| v.to_str().unwrap().to_owned()).unwrap_or_default();
    let body = response.into_body().collect().await.unwrap().to_bytes();
    (status, content_type, String::from_utf8(body.to_vec()).unwrap())
}

#[tokio::test]
async fn serves_a_view_with_the_flow_client_registry() {
    let (status, content_type, body) = get("/").await;

    assert_eq!(status, StatusCode::OK);
    assert!(content_type.starts_with("text/html"), "{content_type}");
    assert!(body.contains("<title>PetClinic :: a Spring Framework demonstration</title>"));
    assert!(body.contains("window.Vaadin"), "the UI tests' driver reads window.Vaadin.Flow.clients");
    assert!(body.contains(r#"<link rel="stylesheet" href="/styles/petclinic.css">"#));
}

#[tokio::test]
async fn serves_the_stylesheet() {
    let (status, content_type, body) = get("/styles/petclinic.css").await;

    assert_eq!(status, StatusCode::OK);
    assert!(content_type.starts_with("text/css"), "{content_type}");
    assert!(body.contains(".pc-navbar"));
}

#[tokio::test]
async fn lists_the_vets_in_the_grid_items() {
    let (_, _, body) = get("/vets").await;

    let start = body.find(r#"<script type="application/json" id="vets-items">"#).unwrap();
    let json = &body[start..];
    let json = &json[json.find('>').unwrap() + 1..json.find("</script>").unwrap()];
    let items: Vec<serde_json::Value> = serde_json::from_str(json).unwrap();
    assert_eq!(items.len(), 6);
    assert_eq!(
        items[2],
        serde_json::json!({ "name": "Linda Douglas", "nameSort": "douglas", "specialties": "dentistry, surgery" })
    );
    assert_eq!(items[0]["specialties"], "none");
}

#[tokio::test]
async fn marks_the_veterinarians_button_active() {
    let (_, _, body) = get("/vets").await;

    assert!(body.contains(r#"class="pc-nav-item active" theme="tertiary" id="nav-vets""#));
    assert!(body.contains(r#"class="pc-nav-item" theme="tertiary" id="nav-owners""#));
}

#[tokio::test]
async fn shows_the_not_found_view_for_an_unknown_path() {
    let (status, content_type, body) = get("/no-such-page").await;

    assert_eq!(status, StatusCode::NOT_FOUND);
    assert!(content_type.starts_with("text/html"), "{content_type}");
    assert!(body.contains(r#"<span class="v-label pc-title">Page not found</span>"#));
    assert!(body.contains(r#"There is no page called "no-such-page"."#), "{body}");
}

#[tokio::test]
async fn shows_the_welcome_view() {
    let (status, _, body) = get("/").await;

    assert_eq!(status, StatusCode::OK);
    assert!(body.contains(r#"<span class="v-label pc-title">Welcome</span>"#));
    assert!(body.contains(r#"<img class="pc-welcome-image" src="/img/pets.svg""#));
    assert!(body.contains(r#"class="pc-nav-item active" theme="tertiary" id="nav-home""#));
}

#[tokio::test]
async fn serves_the_welcome_image() {
    let (status, content_type, _) = get("/img/pets.svg").await;

    assert_eq!(status, StatusCode::OK);
    assert!(content_type.starts_with("image/svg+xml"), "{content_type}");
}

#[tokio::test]
async fn oups_fails_into_the_error_view() {
    let (status, content_type, body) = get("/oups").await;

    assert_eq!(status, StatusCode::INTERNAL_SERVER_ERROR);
    assert!(content_type.starts_with("text/html"), "{content_type}");
    assert!(body.contains(r#"<span class="v-label pc-title">Something happened...</span>"#));
    assert!(body.contains(&format!(r#"id="error-message">{}</span>"#, petclinic::web::CRASH_MESSAGE)));
    assert!(body.contains(r#"class="pc-nav-item active" theme="tertiary" id="nav-oups""#));
}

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

async fn post(path: &str, json: serde_json::Value) -> (StatusCode, serde_json::Value) {
    post_to(&app().await, path, json).await
}

async fn post_to(app: &Router, path: &str, json: serde_json::Value) -> (StatusCode, serde_json::Value) {
    let request = Request::post(path)
        .header(header::CONTENT_TYPE, "application/json")
        .body(Body::from(json.to_string()))
        .unwrap();
    let response = app.clone().oneshot(request).await.unwrap();
    let status = response.status();
    let body = response.into_body().collect().await.unwrap().to_bytes();
    (status, serde_json::from_slice(&body).unwrap_or(serde_json::Value::Null))
}

async fn get_from(app: &Router, path: &str) -> String {
    let response = app.clone().oneshot(Request::get(path).body(Body::empty()).unwrap()).await.unwrap();
    String::from_utf8(response.into_body().collect().await.unwrap().to_bytes().to_vec()).unwrap()
}

#[tokio::test]
async fn find_owners_lists_everyone_or_the_last_name_in_its_path() {
    let (status, _, body) = get("/owners").await;
    assert_eq!(status, StatusCode::OK);
    assert!(body.contains(r#"<vaadin-text-field id="lastName" label="Last name" placeholder="e.g. Davis" value="""#));
    assert_eq!(body.matches(r#""href":"/owner/"#).count(), 10);

    let (_, _, body) = get("/owners/Dav").await;
    assert!(body.contains(r#"value="Dav""#));
    assert_eq!(body.matches(r#""href":"/owner/"#).count(), 2);

    let (_, _, body) = get("/owners/Nobody").await;
    assert!(body.contains(r#" invalid error-message="has not been found""#));
}

#[tokio::test]
async fn the_owner_search_answers_rows_or_an_error() {
    let app = app().await;
    let search = |last_name: &'static str| {
        let app = app.clone();
        async move {
            let response = app
                .oneshot(Request::get(format!("/api/owners?lastName={last_name}")).body(Body::empty()).unwrap())
                .await
                .unwrap();
            let body = response.into_body().collect().await.unwrap().to_bytes();
            serde_json::from_slice::<serde_json::Value>(&body).unwrap()
        }
    };
    let davis = search("%20dav").await;
    assert_eq!(davis["owners"].as_array().unwrap().len(), 2, "trimmed, ignoring case");
    assert_eq!(davis["owners"][0]["name"], "Betty Davis");
    assert_eq!(davis["error"], serde_json::Value::Null);
    let coleman = search("Coleman").await;
    assert_eq!(coleman["owners"][0]["pets"], "Max, Samantha");
    assert_eq!(search("Nobody").await["error"], "has not been found");
}

#[tokio::test]
async fn owner_details_show_the_owner_pets_and_visits() {
    let (status, _, body) = get("/owner/6").await;

    assert_eq!(status, StatusCode::OK);
    assert!(body.contains(r#"<span class="v-label" id="owner-name"><b>Jean Coleman</b></span>"#));
    assert!(body.contains(r#"<div class="pc-card" id="pet-7""#));
    assert!(body.contains(r#"{"date":"2013-01-04","description":"spayed"}"#));
    assert!(body.contains(r#"data-href="/visit-new/6/7""#));
    assert!(body.contains(r#"class="pc-nav-item active" theme="tertiary" id="nav-owners""#));
}

#[tokio::test]
async fn an_unknown_owner_or_pet_fails_as_in_flow() {
    let (status, _, body) = get("/owner/99").await;
    assert_eq!(status, StatusCode::INTERNAL_SERVER_ERROR);
    assert!(body.contains(r#"id="error-message">Owner not found: 99</span>"#));

    let (_, _, body) = get("/pet-edit/6/99").await;
    assert!(body.contains(r#"id="error-message">Pet not found: 6/99</span>"#));

    let (_, _, body) = get("/visit-new/abc").await;
    assert!(body.contains(r#"id="error-message">Owner not found: abc</span>"#));
}

#[tokio::test]
async fn adds_an_owner_and_edits_it() {
    let app = app().await;
    let ada = serde_json::json!({ "values": {
        "firstName": "Ada", "lastName": "Lovelace", "address": "1 Parity Street", "city": "Espoo", "telephone": "0401112222"
    }});

    let (status, saved) = post_to(&app, "/owner-edit/new", ada.clone()).await;
    assert_eq!(status, StatusCode::OK);
    assert_eq!(saved, serde_json::json!({ "location": "/owner/11", "notification": "New Owner Created" }));
    assert!(get_from(&app, "/owner/11").await.contains("<b>Ada Lovelace</b>"));

    let mut edited = ada;
    edited["values"]["city"] = "Vantaa".into();
    let (_, saved) = post_to(&app, "/owner-edit/11", edited).await;
    assert_eq!(saved["notification"], "Owner Values Updated");
    assert!(get_from(&app, "/owner/11").await.contains(r#"id="owner-city">Vantaa</span>"#));
}

#[tokio::test]
async fn an_invalid_owner_is_not_saved() {
    let app = app().await;
    let (status, answer) =
        post_to(&app, "/owner-edit/3", serde_json::json!({ "values": { "telephone": "call me" } })).await;

    assert_eq!(status, StatusCode::UNPROCESSABLE_ENTITY);
    assert_eq!(answer["errors"]["address"], "must not be blank");
    assert_eq!(answer["errors"]["telephone"], "numeric value out of bounds (<10 digits>.<0 digits> expected)");
    assert!(get_from(&app, "/owner/3").await.contains(r#"id="owner-address">2693 Commerce St.</span>"#));
}

#[tokio::test]
async fn validating_a_field_answers_its_error_and_saves_nothing() {
    let (status, answer) =
        post("/owner-edit/new", serde_json::json!({ "values": { "telephone": "abc" }, "validate": "telephone" })).await;

    assert_eq!(status, StatusCode::OK);
    assert_eq!(
        answer,
        serde_json::json!({ "errors": { "telephone": "numeric value out of bounds (<10 digits>.<0 digits> expected)" } })
    );
}

#[tokio::test]
async fn the_pet_form_offers_the_types_and_edits_a_pet() {
    let app = app().await;
    let body = get_from(&app, "/pet-edit/6/8").await;
    assert!(body.contains(r#"<span class="v-label pc-title">Edit Pet</span>"#));
    assert!(body.contains(r#"id="pet-owner">Jean Coleman</span>"#));
    assert!(body.contains(r#"value="Max""#));
    assert!(body.contains("&#34;label&#34;:&#34;bird&#34;"), "the types, in the combo box's properties");

    let rename = serde_json::json!({ "values": { "name": "Maxi", "birthDate": "2012-09-04", "type": "1" } });
    let (status, saved) = post_to(&app, "/pet-edit/6/8", rename).await;
    assert_eq!(status, StatusCode::OK);
    assert_eq!(saved, serde_json::json!({ "location": "/owner/6", "notification": "Pet details has been edited" }));
    assert!(get_from(&app, "/owner/6").await.contains("<b>Maxi</b>"));
}

#[tokio::test]
async fn adds_a_pet_then_a_visit() {
    let app = app().await;
    let bitsy = serde_json::json!({ "values": { "name": "Bitsy", "birthDate": "2021-05-17", "type": "5" } });
    let (_, saved) = post_to(&app, "/pet-edit/1/new", bitsy).await;
    assert_eq!(saved["notification"], "New Pet has been Added");
    let body = get_from(&app, "/owner/1").await;
    assert!(body.contains(r#"<div class="pc-card" id="pet-14""#));
    assert!(body.contains(r#"<span class="v-label">2021-05-17</span>"#));

    let visit = serde_json::json!({ "values": { "date": "2026-11-30", "description": "wing check" } });
    let (_, saved) = post_to(&app, "/visit-new/1/14", visit).await;
    assert_eq!(saved, serde_json::json!({ "location": "/owner/1", "notification": "Your visit has been booked" }));
    assert!(get_from(&app, "/owner/1").await.contains(r#"{"date":"2026-11-30","description":"wing check"}"#));
}

#[tokio::test]
async fn the_visit_form_shows_the_pet_and_starts_today() {
    let (status, _, body) = get("/visit-new/6/7").await;

    assert_eq!(status, StatusCode::OK);
    assert!(body.contains(r#"[{"name":"Samantha","birthDate":"2012-09-04","type":"cat","owner":"Jean Coleman"}]"#));
    let today = chrono::Local::now().date_naive().to_string();
    assert!(body.contains(&format!(r#"data-field="date" value="{today}""#)));
}

//! Spring PetClinic, Vaadin edition, in Rust: the server renders pages of Vaadin web components, which the browser
//! runs with the Lumo theme, as the Flow application's client does.

pub mod db;
pub mod owner;
pub mod params;
pub mod validation;
pub mod vet;
pub mod web;

use axum::Router;

/// The whole application on a new in-memory database.
pub async fn app(files: web::StaticFiles) -> anyhow::Result<Router> {
    let pool = db::connect().await?;
    let state =
        web::AppState { owners: owner::OwnerRepository::new(pool.clone()), vets: vet::VetRepository::new(pool) };
    Ok(web::router(state, files))
}

use std::net::SocketAddr;
use std::path::PathBuf;

use petclinic::web::StaticFiles;
use tracing_subscriber::EnvFilter;

/// Serves the PetClinic on `PORT` (8080 by default, as the Flow application), on every interface.
/// `PETCLINIC_ASSETS` and `PETCLINIC_PUBLIC` override where the static files are read from.
#[tokio::main]
async fn main() -> anyhow::Result<()> {
    tracing_subscriber::fmt()
        .with_env_filter(EnvFilter::try_from_default_env().unwrap_or_else(|_| EnvFilter::new("info")))
        .init();

    let port: u16 = std::env::var("PORT").ok().map(|p| p.parse()).transpose()?.unwrap_or(8080);
    let mut files = StaticFiles::default();
    if let Ok(dir) = std::env::var("PETCLINIC_ASSETS") {
        files.assets = PathBuf::from(dir);
    }
    if let Ok(dir) = std::env::var("PETCLINIC_PUBLIC") {
        files.public = PathBuf::from(dir);
    }

    let app = petclinic::app(files).await?;
    let address = SocketAddr::from(([0, 0, 0, 0], port));
    let listener = tokio::net::TcpListener::bind(address).await?;
    tracing::info!("PetClinic on http://localhost:{port}");
    axum::serve(listener, app).with_graceful_shutdown(shutdown()).await?;
    Ok(())
}

async fn shutdown() {
    let _ = tokio::signal::ctrl_c().await;
}

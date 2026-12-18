//! Veterinarians and their specialties: the `vet` package of the Spring application.

use std::sync::Arc;

use sqlx::SqlitePool;
use tokio::sync::OnceCell;

/// A veterinarian with the names of their specialties, sorted.
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct Vet {
    pub id: i64,
    pub first_name: String,
    pub last_name: String,
    pub specialties: Vec<String>,
}

impl Vet {
    pub fn full_name(&self) -> String {
        format!("{} {}", self.first_name, self.last_name)
    }

    /// Comma separated specialties, or "none".
    pub fn specialties_as_text(&self) -> String {
        if self.specialties.is_empty() { "none".to_owned() } else { self.specialties.join(", ") }
    }
}

/// Reads the veterinarians. The list is read once and kept, as the Spring application's `@Cacheable("vets")` does with
/// Spring's default cache, which never expires: no screen changes veterinarians.
#[derive(Clone)]
pub struct VetRepository {
    pool: SqlitePool,
    cache: Arc<OnceCell<Arc<Vec<Vet>>>>,
}

impl VetRepository {
    pub fn new(pool: SqlitePool) -> Self {
        Self { pool, cache: Arc::new(OnceCell::new()) }
    }

    /// Every veterinarian, in id order.
    pub async fn find_all(&self) -> sqlx::Result<Arc<Vec<Vet>>> {
        self.cache.get_or_try_init(|| async { Ok(Arc::new(self.load().await?)) }).await.cloned()
    }

    async fn load(&self) -> sqlx::Result<Vec<Vet>> {
        let rows: Vec<(i64, String, String, Option<String>)> = sqlx::query_as(
            "SELECT v.id, v.first_name, v.last_name, s.name
               FROM vets v
               LEFT JOIN vet_specialties vs ON vs.vet_id = v.id
               LEFT JOIN specialties s ON s.id = vs.specialty_id
              ORDER BY v.id, s.name",
        )
        .fetch_all(&self.pool)
        .await?;

        let mut vets: Vec<Vet> = Vec::new();
        for (id, first_name, last_name, specialty) in rows {
            if vets.last().is_none_or(|vet| vet.id != id) {
                vets.push(Vet { id, first_name, last_name, specialties: Vec::new() });
            }
            if let Some(name) = specialty {
                vets.last_mut().expect("pushed above").specialties.push(name);
            }
        }
        Ok(vets)
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    async fn repository() -> VetRepository {
        VetRepository::new(crate::db::connect().await.unwrap())
    }

    #[tokio::test]
    async fn finds_every_vet_with_sorted_specialties() {
        let vets = repository().await.find_all().await.unwrap();

        assert_eq!(vets.len(), 6);
        let douglas = vets.iter().find(|v| v.last_name == "Douglas").unwrap();
        assert_eq!(douglas.full_name(), "Linda Douglas");
        assert_eq!(douglas.specialties, ["dentistry", "surgery"]);
        assert_eq!(douglas.specialties_as_text(), "dentistry, surgery");
        let carter = vets.iter().find(|v| v.last_name == "Carter").unwrap();
        assert_eq!(carter.specialties_as_text(), "none");
    }

    #[tokio::test]
    async fn reads_the_database_once() {
        let repository = repository().await;
        let first = repository.find_all().await.unwrap();

        sqlx::query("DELETE FROM vet_specialties").execute(&repository.pool).await.unwrap();
        sqlx::query("DELETE FROM vets").execute(&repository.pool).await.unwrap();

        let second = repository.find_all().await.unwrap();
        assert!(Arc::ptr_eq(&first, &second));
        assert_eq!(second.len(), 6);
    }
}

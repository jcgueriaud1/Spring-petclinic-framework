//! Owners, their pets and the pets' visits: the `owner` package of the Spring application.

use std::collections::HashMap;

use chrono::NaiveDate;
use sqlx::{QueryBuilder, Sqlite, SqlitePool};

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct Owner {
    pub id: i64,
    pub first_name: String,
    pub last_name: String,
    pub address: String,
    pub city: String,
    pub telephone: String,
    /// Sorted by name, ignoring case.
    pub pets: Vec<Pet>,
}

impl Owner {
    pub fn full_name(&self) -> String {
        format!("{} {}", self.first_name, self.last_name)
    }

    pub fn pet(&self, id: i64) -> Option<&Pet> {
        self.pets.iter().find(|pet| pet.id == id)
    }

    /// The owner's pet with that name, ignoring case, other than `except`: what a pet named so would clash with.
    pub fn other_pet_named(&self, name: &str, except: Option<i64>) -> Option<&Pet> {
        self.pets.iter().find(|pet| Some(pet.id) != except && pet.name.to_lowercase() == name.to_lowercase())
    }
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct Pet {
    pub id: i64,
    pub name: String,
    pub birth_date: Option<NaiveDate>,
    pub pet_type: PetType,
    /// The most recent first.
    pub visits: Vec<Visit>,
}

#[derive(Debug, Clone, PartialEq, Eq, sqlx::FromRow)]
pub struct PetType {
    pub id: i64,
    pub name: String,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct Visit {
    pub id: i64,
    pub date: Option<NaiveDate>,
    pub description: String,
}

/// What an owner's form saves.
#[derive(Debug, Clone, Default)]
pub struct OwnerValues {
    pub first_name: String,
    pub last_name: String,
    pub address: String,
    pub city: String,
    pub telephone: String,
}

/// What a pet's form saves.
#[derive(Debug, Clone)]
pub struct PetValues {
    pub name: String,
    pub birth_date: NaiveDate,
    pub type_id: i64,
}

#[derive(Clone)]
pub struct OwnerRepository {
    pool: SqlitePool,
}

type OwnerRow = (i64, Option<String>, Option<String>, Option<String>, Option<String>, Option<String>);
type PetRow = (i64, i64, Option<String>, Option<NaiveDate>, i64, Option<String>);
type VisitRow = (i64, i64, Option<NaiveDate>, Option<String>);

const OWNER_COLUMNS: &str = "SELECT id, first_name, last_name, address, city, telephone FROM owners";

impl OwnerRepository {
    pub fn new(pool: SqlitePool) -> Self {
        Self { pool }
    }

    /// The owners whose last name starts with `last_name`, ignoring case, by last name and first name.
    pub async fn find_by_last_name(&self, last_name: &str) -> sqlx::Result<Vec<Owner>> {
        let pattern = format!("{}%", escape_like(&last_name.to_lowercase()));
        let rows: Vec<OwnerRow> = sqlx::query_as(&format!(
            "{OWNER_COLUMNS} WHERE LOWER(last_name) LIKE ? ESCAPE '\\' ORDER BY last_name, first_name"
        ))
        .bind(pattern)
        .fetch_all(&self.pool)
        .await?;
        self.with_pets(rows).await
    }

    pub async fn find_by_id(&self, id: i64) -> sqlx::Result<Option<Owner>> {
        let rows: Vec<OwnerRow> =
            sqlx::query_as(&format!("{OWNER_COLUMNS} WHERE id = ?")).bind(id).fetch_all(&self.pool).await?;
        Ok(self.with_pets(rows).await?.pop())
    }

    /// Every pet type, by name.
    pub async fn find_pet_types(&self) -> sqlx::Result<Vec<PetType>> {
        sqlx::query_as("SELECT id, name FROM types ORDER BY name").fetch_all(&self.pool).await
    }

    /// Saves a new owner; returns its id.
    pub async fn insert_owner(&self, values: &OwnerValues) -> sqlx::Result<i64> {
        let id =
            sqlx::query("INSERT INTO owners (first_name, last_name, address, city, telephone) VALUES (?, ?, ?, ?, ?)")
                .bind(&values.first_name)
                .bind(&values.last_name)
                .bind(&values.address)
                .bind(&values.city)
                .bind(&values.telephone)
                .execute(&self.pool)
                .await?
                .last_insert_rowid();
        Ok(id)
    }

    pub async fn update_owner(&self, id: i64, values: &OwnerValues) -> sqlx::Result<()> {
        sqlx::query(
            "UPDATE owners SET first_name = ?, last_name = ?, address = ?, city = ?, telephone = ? WHERE id = ?",
        )
        .bind(&values.first_name)
        .bind(&values.last_name)
        .bind(&values.address)
        .bind(&values.city)
        .bind(&values.telephone)
        .bind(id)
        .execute(&self.pool)
        .await?;
        Ok(())
    }

    /// Saves a new pet of the owner; returns its id.
    pub async fn insert_pet(&self, owner_id: i64, values: &PetValues) -> sqlx::Result<i64> {
        let id = sqlx::query("INSERT INTO pets (name, birth_date, type_id, owner_id) VALUES (?, ?, ?, ?)")
            .bind(&values.name)
            .bind(values.birth_date)
            .bind(values.type_id)
            .bind(owner_id)
            .execute(&self.pool)
            .await?
            .last_insert_rowid();
        Ok(id)
    }

    pub async fn update_pet(&self, owner_id: i64, pet_id: i64, values: &PetValues) -> sqlx::Result<()> {
        sqlx::query("UPDATE pets SET name = ?, birth_date = ?, type_id = ? WHERE id = ? AND owner_id = ?")
            .bind(&values.name)
            .bind(values.birth_date)
            .bind(values.type_id)
            .bind(pet_id)
            .bind(owner_id)
            .execute(&self.pool)
            .await?;
        Ok(())
    }

    /// Saves a new visit of the pet; returns its id.
    pub async fn insert_visit(&self, pet_id: i64, date: NaiveDate, description: &str) -> sqlx::Result<i64> {
        let id = sqlx::query("INSERT INTO visits (pet_id, visit_date, description) VALUES (?, ?, ?)")
            .bind(pet_id)
            .bind(date)
            .bind(description)
            .execute(&self.pool)
            .await?
            .last_insert_rowid();
        Ok(id)
    }

    /// The owners of the rows, in their order, with their pets and the pets' visits: three queries, whatever the
    /// number of owners.
    async fn with_pets(&self, rows: Vec<OwnerRow>) -> sqlx::Result<Vec<Owner>> {
        if rows.is_empty() {
            return Ok(Vec::new());
        }
        let owner_ids: Vec<i64> = rows.iter().map(|row| row.0).collect();

        let mut query = QueryBuilder::<Sqlite>::new(
            "SELECT p.id, p.owner_id, p.name, p.birth_date, t.id, t.name FROM pets p JOIN types t ON t.id = p.type_id \
             WHERE p.owner_id IN ",
        );
        push_ids(&mut query, &owner_ids);
        let pet_rows: Vec<PetRow> = query.build_query_as().fetch_all(&self.pool).await?;

        let mut visits: HashMap<i64, Vec<Visit>> = HashMap::new();
        if !pet_rows.is_empty() {
            let pet_ids: Vec<i64> = pet_rows.iter().map(|row| row.0).collect();
            let mut query =
                QueryBuilder::<Sqlite>::new("SELECT id, pet_id, visit_date, description FROM visits WHERE pet_id IN ");
            push_ids(&mut query, &pet_ids);
            query.push(" ORDER BY visit_date IS NULL, visit_date DESC, id");
            let visit_rows: Vec<VisitRow> = query.build_query_as().fetch_all(&self.pool).await?;
            for (id, pet_id, date, description) in visit_rows {
                visits.entry(pet_id).or_default().push(Visit {
                    id,
                    date,
                    description: description.unwrap_or_default(),
                });
            }
        }

        let mut pets: HashMap<i64, Vec<Pet>> = HashMap::new();
        for (id, owner_id, name, birth_date, type_id, type_name) in pet_rows {
            pets.entry(owner_id).or_default().push(Pet {
                id,
                name: name.unwrap_or_default(),
                birth_date,
                pet_type: PetType { id: type_id, name: type_name.unwrap_or_default() },
                visits: visits.remove(&id).unwrap_or_default(),
            });
        }

        Ok(rows
            .into_iter()
            .map(|(id, first_name, last_name, address, city, telephone)| {
                let mut pets = pets.remove(&id).unwrap_or_default();
                pets.sort_by_cached_key(|pet| pet.name.to_lowercase());
                Owner {
                    id,
                    first_name: first_name.unwrap_or_default(),
                    last_name: last_name.unwrap_or_default(),
                    address: address.unwrap_or_default(),
                    city: city.unwrap_or_default(),
                    telephone: telephone.unwrap_or_default(),
                    pets,
                }
            })
            .collect())
    }
}

/// `(1, 2, 3)`, each id a bound parameter.
fn push_ids(query: &mut QueryBuilder<'_, Sqlite>, ids: &[i64]) {
    query.push("(");
    let mut list = query.separated(", ");
    for id in ids {
        list.push_bind(*id);
    }
    query.push(")");
}

/// The text of a `LIKE ... ESCAPE '\'` pattern that matches `text` literally.
fn escape_like(text: &str) -> String {
    text.replace('\\', "\\\\").replace('%', "\\%").replace('_', "\\_")
}

#[cfg(test)]
mod tests {
    use super::*;

    async fn owners() -> OwnerRepository {
        OwnerRepository::new(crate::db::connect().await.unwrap())
    }

    /// The tests of the Spring application's `OwnerRepositoryTests`, then this repository's own.
    #[tokio::test]
    async fn finds_owners_by_last_name_prefix_ignoring_case() {
        let owners = owners().await;
        assert_eq!(owners.find_by_last_name("Davis").await.unwrap().len(), 2);
        assert_eq!(owners.find_by_last_name("dav").await.unwrap().len(), 2);
        assert!(owners.find_by_last_name("Daviss").await.unwrap().is_empty());
        assert_eq!(owners.find_by_last_name("").await.unwrap().len(), 10);
    }

    #[tokio::test]
    async fn loads_owner_with_pets_and_visits() {
        let owner = owners().await.find_by_id(6).await.unwrap().unwrap();
        assert_eq!(owner.last_name, "Coleman");
        assert_eq!(owner.pets.len(), 2);
        let samantha = owner.other_pet_named("Samantha", None).unwrap();
        assert_eq!(samantha.pet_type.name, "cat");
        let descriptions: Vec<&str> = samantha.visits.iter().map(|v| v.description.as_str()).collect();
        assert_eq!(descriptions, ["spayed", "rabies shot"]);
    }

    #[tokio::test]
    async fn inserts_owner() {
        let owners = owners().await;
        let values = OwnerValues {
            first_name: "Sam".into(),
            last_name: "Schultz".into(),
            address: "4, Evans Street".into(),
            city: "Wollongong".into(),
            telephone: "4444444444".into(),
        };
        let id = owners.insert_owner(&values).await.unwrap();
        assert_eq!(id, 11);
        assert_eq!(owners.find_by_last_name("Schultz").await.unwrap().len(), 1);
    }

    #[tokio::test]
    async fn adds_pet_and_visit_to_an_owner() {
        let owners = owners().await;
        let types = owners.find_pet_types().await.unwrap();
        let today = chrono::Local::now().date_naive();
        let values = PetValues { name: "bowser".into(), birth_date: today, type_id: types[0].id };
        let pet_id = owners.insert_pet(6, &values).await.unwrap();

        let reloaded = owners.find_by_id(6).await.unwrap().unwrap();
        assert_eq!(reloaded.pets.len(), 3);
        assert_eq!(reloaded.pet(pet_id).unwrap().name, "bowser");

        owners.insert_visit(pet_id, today, "test").await.unwrap();
        assert_eq!(owners.find_by_id(6).await.unwrap().unwrap().pet(pet_id).unwrap().visits.len(), 1);
    }

    #[tokio::test]
    async fn updates_owner_and_pet() {
        let owners = owners().await;
        let mut owner = owners.find_by_id(3).await.unwrap().unwrap();
        let values = OwnerValues { city: "Vantaa".into(), ..values_of(&owner) };
        owners.update_owner(3, &values).await.unwrap();
        owner.city = "Vantaa".into();
        let reloaded = owners.find_by_id(3).await.unwrap().unwrap();
        assert_eq!(reloaded, owner);

        let pet = &reloaded.pets[0];
        let date = NaiveDate::from_ymd_opt(2020, 1, 2).unwrap();
        owners.update_pet(3, pet.id, &PetValues { name: "Rosie".into(), birth_date: date, type_id: 1 }).await.unwrap();
        let pet = owners.find_by_id(3).await.unwrap().unwrap().pets[0].clone();
        assert_eq!((pet.name.as_str(), pet.birth_date, pet.pet_type.name.as_str()), ("Rosie", Some(date), "cat"));
    }

    #[tokio::test]
    async fn sorts_pets_by_name_and_visits_most_recent_first() {
        let owner = owners().await.find_by_id(6).await.unwrap().unwrap();
        let names: Vec<&str> = owner.pets.iter().map(|p| p.name.as_str()).collect();
        assert_eq!(names, ["Max", "Samantha"]);
        let dates: Vec<String> = owner.pets[1].visits.iter().map(|v| v.date.unwrap().to_string()).collect();
        assert_eq!(dates, ["2013-01-04", "2013-01-01"]);
    }

    #[tokio::test]
    async fn searches_like_wildcards_literally() {
        let owners = owners().await;
        assert!(owners.find_by_last_name("%").await.unwrap().is_empty());
        assert!(owners.find_by_last_name("_").await.unwrap().is_empty());
    }

    #[tokio::test]
    async fn knows_which_pet_a_name_clashes_with() {
        let owner = owners().await.find_by_id(6).await.unwrap().unwrap();
        let max = owner.other_pet_named("max", None).unwrap().id;
        assert_eq!(owner.other_pet_named("MAX", Some(7)).map(|p| p.id), Some(max));
        assert!(owner.other_pet_named("Max", Some(max)).is_none(), "a pet doesn't clash with itself");
        assert!(owner.other_pet_named("Rex", None).is_none());
    }

    fn values_of(owner: &Owner) -> OwnerValues {
        OwnerValues {
            first_name: owner.first_name.clone(),
            last_name: owner.last_name.clone(),
            address: owner.address.clone(),
            city: owner.city.clone(),
            telephone: owner.telephone.clone(),
        }
    }
}

//! The database: SQLite in memory, created and filled at startup, as the Spring application does with H2.

use sqlx::SqlitePool;
use sqlx::sqlite::{SqliteConnectOptions, SqlitePoolOptions};

/// The SQLite version of the schema.
const SCHEMA: &str = include_str!("../db/schema.sql");

/// The Spring application's sample data, shared while both applications exist: one copy of the data to keep equal.
const DATA: &str = include_str!("../../src/main/resources/db/h2/data.sql");

/// A new in-memory database with the schema and the sample data.
///
/// An in-memory SQLite database lives as long as its connection, so the pool holds exactly one connection and never
/// closes it. The PetClinic's load is a few users at a time: one connection serves it.
pub async fn connect() -> anyhow::Result<SqlitePool> {
    let options = SqliteConnectOptions::new().in_memory(true).foreign_keys(true);
    let pool = SqlitePoolOptions::new()
        .min_connections(1)
        .max_connections(1)
        .idle_timeout(None)
        .max_lifetime(None)
        .connect_with(options)
        .await?;
    sqlx::raw_sql(SCHEMA).execute(&pool).await?;
    sqlx::raw_sql(&sqlite_data(DATA)).execute(&pool).await?;
    Ok(pool)
}

/// The H2 inserts as SQLite reads them: H2's `default` id becomes `NULL`, which gives an `INTEGER PRIMARY KEY` its
/// next value. The H2 file uses no other syntax SQLite lacks.
fn sqlite_data(h2: &str) -> String {
    h2.replace("VALUES (default,", "VALUES (NULL,")
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn replaces_only_the_default_id() {
        assert_eq!(
            sqlite_data("INSERT INTO vets VALUES (default, 'James', 'Carter');"),
            "INSERT INTO vets VALUES (NULL, 'James', 'Carter');"
        );
    }

    #[tokio::test]
    async fn loads_the_sample_data() {
        let pool = connect().await.unwrap();
        let count = |table: &'static str| {
            let pool = pool.clone();
            async move {
                sqlx::query_scalar::<_, i64>(&format!("SELECT COUNT(*) FROM {table}")).fetch_one(&pool).await.unwrap()
            }
        };
        assert_eq!(count("vets").await, 6);
        assert_eq!(count("specialties").await, 3);
        assert_eq!(count("owners").await, 10);
        assert_eq!(count("pets").await, 13);
        assert_eq!(count("visits").await, 4);
    }
}

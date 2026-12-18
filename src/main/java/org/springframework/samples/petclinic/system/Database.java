package org.springframework.samples.petclinic.system;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

import org.h2.jdbcx.JdbcConnectionPool;

/**
 * The H2 database, in memory, loaded from {@code db/h2/schema.sql} and {@code data.sql}, with the few JDBC helpers
 * the repositories need. A transaction ({@link #inTransaction}) holds its connection for the current thread: the
 * helpers called inside it use that connection.
 */
public final class Database implements AutoCloseable {

    private final JdbcConnectionPool pool;
    private final ThreadLocal<Connection> transaction = new ThreadLocal<>();

    private Database(String url) {
        this.pool = JdbcConnectionPool.create(url, "sa", "");
        this.pool.setMaxConnections(10);
    }

    /** A new in-memory database with the PetClinic schema and data. */
    public static Database inMemory(String name) {
        Database database = new Database("jdbc:h2:mem:" + name + ";DB_CLOSE_DELAY=-1");
        database.run("RUNSCRIPT FROM 'classpath:/db/h2/schema.sql'");
        database.run("RUNSCRIPT FROM 'classpath:/db/h2/data.sql'");
        return database;
    }

    /** Reads one row of a result set. */
    @FunctionalInterface
    public interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    /** Handles one row of a result set. */
    @FunctionalInterface
    public interface RowHandler {
        void handle(ResultSet rs) throws SQLException;
    }

    public <T> List<T> query(String sql, RowMapper<T> mapper, Object... params) {
        List<T> rows = new ArrayList<>();
        forEach(sql, rs -> rows.add(mapper.map(rs)), params);
        return rows;
    }

    public void forEach(String sql, RowHandler handler, Object... params) {
        withConnection(connection -> {
            try (PreparedStatement statement = prepare(connection, sql, false, params);
                    ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    handler.handle(rs);
                }
            }
            return null;
        });
    }

    public int update(String sql, Object... params) {
        return withConnection(connection -> {
            try (PreparedStatement statement = prepare(connection, sql, false, params)) {
                return statement.executeUpdate();
            }
        });
    }

    /** Runs an INSERT and returns the generated {@code id}. */
    public int insert(String sql, Object... params) {
        return withConnection(connection -> {
            try (PreparedStatement statement = prepare(connection, sql, true, params)) {
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    keys.next();
                    return keys.getInt(1);
                }
            }
        });
    }

    /** Runs the work in one transaction: committed if it returns, rolled back if it throws. */
    public <T> T inTransaction(Supplier<T> work) {
        if (transaction.get() != null) {
            return work.get();
        }
        try (Connection connection = pool.getConnection()) {
            connection.setAutoCommit(false);
            transaction.set(connection);
            try {
                T result = work.get();
                connection.commit();
                return result;
            } catch (RuntimeException | Error e) {
                connection.rollback();
                throw e;
            } finally {
                transaction.remove();
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }

    /** {@code ?, ?, ?} for an IN list of that many values. */
    public static String placeholders(Collection<?> values) {
        return String.join(", ", Collections.nCopies(values.size(), "?"));
    }

    @Override
    public void close() {
        run("SHUTDOWN");
        pool.dispose();
    }

    private void run(String sql) {
        withConnection(connection -> {
            try (Statement statement = connection.createStatement()) {
                statement.execute(sql);
            }
            return null;
        });
    }

    @FunctionalInterface
    private interface ConnectionWork<T> {
        T run(Connection connection) throws SQLException;
    }

    private <T> T withConnection(ConnectionWork<T> work) {
        try {
            Connection current = transaction.get();
            if (current != null) {
                return work.run(current);
            }
            try (Connection connection = pool.getConnection()) {
                return work.run(connection);
            }
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }

    private static PreparedStatement prepare(Connection connection, String sql, boolean keys, Object... params)
            throws SQLException {
        PreparedStatement statement = keys ? connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)
                : connection.prepareStatement(sql);
        int index = 1;
        for (Object param : params) {
            if (param instanceof Collection<?> values) {
                for (Object value : values) {
                    statement.setObject(index++, value);
                }
            } else {
                statement.setObject(index++, param);
            }
        }
        return statement;
    }

    /** A failed database call. */
    public static class DataAccessException extends RuntimeException {
        DataAccessException(SQLException cause) {
            super(cause.getMessage(), cause);
        }
    }
}

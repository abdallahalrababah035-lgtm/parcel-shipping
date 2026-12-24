package com.parcelship.dao.sqlite;

import com.parcelship.dao.TransactionRunner;
import com.parcelship.exception.DataAccessException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Opens the SQLite file, creates the tables and runs SQL for the DAO classes. */
public class Database implements TransactionRunner, AutoCloseable {

    private static final String SCHEMA_FILE = "/schema.sql";

    private final Connection connection;

    public Database(Path file) {
        try {
            connection = DriverManager.getConnection("jdbc:sqlite:" + file);
            createTables();
        } catch (SQLException | IOException e) {
            throw new DataAccessException("Could not open the database", e);
        }
    }

    /** Converts one result row into an object. */
    @FunctionalInterface
    interface RowMapper<T> {
        T map(ResultSet row) throws SQLException;
    }

    void update(String sql, Object... values) {
        try (PreparedStatement statement = prepare(sql, values)) {
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not save the data", e);
        }
    }

    /** Runs an INSERT and returns the id of the new row. */
    long insert(String sql, Object... values) {
        update(sql, values);
        return queryNumber("SELECT last_insert_rowid()");
    }

    <T> List<T> query(String sql, RowMapper<T> mapper, Object... values) {
        try (PreparedStatement statement = prepare(sql, values);
                ResultSet rows = statement.executeQuery()) {
            List<T> results = new ArrayList<>();
            while (rows.next()) {
                results.add(mapper.map(rows));
            }
            return results;
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the data", e);
        }
    }

    /** Runs a query that returns one number. */
    long queryNumber(String sql, Object... values) {
        return query(sql, row -> row.getLong(1), values).get(0);
    }

    @Override
    public <T> T inTransaction(Supplier<T> work) {
        try {
            connection.setAutoCommit(false);
            try {
                T result = work.get();
                connection.commit();
                return result;
            } catch (RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not complete the changes", e);
        }
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (SQLException e) {
            throw new DataAccessException("Could not close the database", e);
        }
    }

    private PreparedStatement prepare(String sql, Object... values) throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        for (int i = 0; i < values.length; i++) {
            statement.setObject(i + 1, values[i]);
        }
        return statement;
    }

    private void createTables() throws SQLException, IOException {
        try (InputStream file = Database.class.getResourceAsStream(SCHEMA_FILE);
                Statement statement = connection.createStatement()) {
            String schema = new String(file.readAllBytes(), StandardCharsets.UTF_8);
            for (String command : schema.split(";")) {
                if (!command.isBlank()) {
                    statement.execute(command);
                }
            }
        }
    }
}

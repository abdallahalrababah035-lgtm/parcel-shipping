package com.parcelship.dao.sqlite;

import com.parcelship.dao.CustomerDao;
import com.parcelship.model.Customer;
import com.parcelship.model.CustomerStatus;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Customer data in SQLite. */
public class SqliteCustomerDao implements CustomerDao {

    private final Database database;

    public SqliteCustomerDao(Database database) {
        this.database = database;
    }

    @Override
    public long insert(String name, String phone, String address, LocalDateTime createdAt) {
        return database.insert("INSERT INTO customers (name, phone, address, created_at) VALUES (?, ?, ?, ?)",
                name, phone, address, SqlValues.toText(createdAt));
    }

    @Override
    public void update(long id, String name, String phone, String address) {
        database.update("UPDATE customers SET name = ?, phone = ?, address = ? WHERE id = ?",
                name, phone, address, id);
    }

    @Override
    public void updateStatus(long id, CustomerStatus status) {
        database.update("UPDATE customers SET status = ? WHERE id = ?", status.name(), id);
    }

    @Override
    public Optional<Customer> findById(long id) {
        return find("SELECT * FROM customers WHERE id = ?", id).stream().findFirst();
    }

    @Override
    public Optional<Customer> findByPhone(String phone) {
        return find("SELECT * FROM customers WHERE phone = ?", phone).stream().findFirst();
    }

    @Override
    public List<Customer> search(String text) {
        return find("""
                SELECT * FROM customers
                WHERE instr(lower(name), lower(?)) > 0 OR instr(phone, ?) > 0
                ORDER BY name
                """, text, text);
    }

    private List<Customer> find(String sql, Object... values) {
        return database.query(sql, this::toCustomer, values);
    }

    private Customer toCustomer(ResultSet row) throws SQLException {
        return new Customer(
                row.getLong("id"),
                row.getString("name"),
                row.getString("phone"),
                row.getString("address"),
                CustomerStatus.valueOf(row.getString("status")),
                SqlValues.readDateTime(row, "created_at"));
    }
}
